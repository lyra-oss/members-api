package edu.lyra.members.api.kid.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.person.PersonDirectory;
import edu.lyra.members.api.school.ClassroomDirectory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;

/**
 * Who may do what with a kid. An admin may do everything. Anyone else needs the matching token role and a relation to
 * the kid:
 * <ul>
 *     <li>their <b>parent</b> reads, edits and deletes them;</li>
 *     <li>the <b>tutor</b> of their classroom reads and edits them, and moves them in or out;</li>
 *     <li>the <b>director</b> of the classroom's school reads them, and moves them in or out;</li>
 *     <li>a <b>teacher</b> of the classroom only reads them.</li>
 * </ul>
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Slf4j
@RequiredArgsConstructor
class KidPolicy {

    private static final String PARENT = "parent";

    private final PersonDirectory    personDirectory;
    private final ClassroomDirectory classroomDirectory;

    void authorizeCreate(final UUID subject) {
        log.debug("Authorizing kid creation for subject {}", subject);
        if(! (AuthenticatedPrincipal.hasRole(PARENT) && this.personDirectory.lockIfParent(subject))) {
            throw new AccessDeniedException("Authenticated user cannot register this kid");
        }
    }

    void authorizeRead(final Kid kid) {
        log.debug("Authorizing the reading of kid {}", kid.getId());
        final UUID    classroomId = kid.getClassroomId();
        final boolean mayRead     = AuthenticatedPrincipal.isAdmin() || this.isOwnKid(kid) ||
                                    classroomId != null && this.worksWith(classroomId);
        if(! mayRead) {
            throw new AccessDeniedException("Authenticated user cannot read this kid");
        }
    }

    private boolean isOwnKid(final Kid kid) {
        return AuthenticatedPrincipal.isSelf(PARENT, kid.getParentId());
    }

    private boolean worksWith(final UUID classroomId) {
        return this.isTeacherOf(classroomId) || this.isDirectorOf(classroomId);
    }

    private boolean isTeacherOf(final UUID classroomId) {
        return currentTeacher().filter(id -> this.classroomDirectory.isTaughtOrTutoredBy(classroomId, id))
                               .isPresent();
    }

    private static Optional<UUID> currentTeacher() {
        return AuthenticatedPrincipal.currentId().filter(_ -> AuthenticatedPrincipal.hasRole("teacher"));
    }

    private boolean isDirectorOf(final UUID classroomId) {
        return currentTeacher().filter(id -> this.classroomDirectory.isDirectedBy(classroomId, id)).isPresent();
    }

    /**
     * Authorizes each kind of change on its own: only an admin changes the parent, moving needs the rights of an
     * enrolment, and anything else needs the right to edit the kid as they are now.
     */
    void authorizeUpdate(final Kid kid, final UpdateKidCommand command) {
        log.debug("Authorizing update of kid {}", kid.getId());
        if(AuthenticatedPrincipal.isAdmin()) {
            return;
        }
        if(isChange(command.parent(), kid.getParentId())) {
            throw new AccessDeniedException("Authenticated user cannot bind this kid to a different parent");
        }
        final boolean moves = isChange(command.classroom(), kid.getClassroomId());
        if(moves) {
            this.authorizeEnrolment(kid, command.classroom());
        }
        final boolean mayEdit = this.isOwnKid(kid) || this.isTutorOf(kid.getClassroomId());
        if((command.editsDetails() || ! moves) && ! mayEdit) {
            throw new AccessDeniedException("Authenticated user cannot update this kid");
        }
    }

    private static boolean isChange(final UUID requested, final UUID current) {
        return requested != null && ! requested.equals(current);
    }

    /**
     * Moving a kid takes rights over the classroom they join and over the one they leave, if any.
     */
    void authorizeEnrolment(final Kid kid, final UUID classroomId) {
        log.debug("Authorizing the enrolment of kid {} into classroom {}", kid.getId(), classroomId);
        final UUID    current = kid.getClassroomId();
        final boolean mayMove = AuthenticatedPrincipal.isAdmin() ||
                                this.managesRosterOf(classroomId) &&
                                (current == null || this.managesRosterOf(current));
        if(! mayMove) {
            throw new AccessDeniedException("Authenticated user cannot enroll this kid into this classroom");
        }
    }

    private boolean managesRosterOf(final UUID classroomId) {
        return this.isTutorOf(classroomId) || this.isDirectorOf(classroomId);
    }

    private boolean isTutorOf(final UUID classroomId) {
        return classroomId != null && this.classroomDirectory.tutorOf(classroomId)
                .filter(tutorId -> AuthenticatedPrincipal.isSelf("teacher", tutorId)).isPresent();
    }

    void authorizeDelete(final Kid kid) {
        log.debug("Authorizing deletion of kid {}", kid.getId());
        if(! (AuthenticatedPrincipal.isAdmin() || this.isOwnKid(kid))) {
            throw new AccessDeniedException("Authenticated user cannot delete this kid");
        }
    }

    /**
     * A parent can only claim a kid they registered, and never from another parent.
     */
    void authorizeBinding(final Kid kid, final UUID parentId) {
        log.debug("Authorizing binding of kid {} to parent {}", kid.getId(), parentId);
        if(AuthenticatedPrincipal.isAdmin()) {
            return;
        }
        final boolean claimable = kid.getParentId() == null || kid.getParentId().equals(parentId);
        final boolean mayClaim  = AuthenticatedPrincipal.isSelf(PARENT, parentId) && claimable &&
                                  this.wasCreatedByCurrentPrincipal(kid);
        if(! mayClaim) {
            throw new AccessDeniedException("Authenticated user cannot bind this kid to this parent");
        }
    }

    private boolean wasCreatedByCurrentPrincipal(final Kid kid) {
        return AuthenticatedPrincipal.currentId().map(id -> id.toString().equals(kid.getCreatedBy())).orElse(false);
    }

    void authorizeUnenrolment(final UUID classroomId) {
        log.debug("Authorizing the removal of a kid from classroom {}", classroomId);
        if(! (AuthenticatedPrincipal.isAdmin() || this.managesRosterOf(classroomId))) {
            throw new AccessDeniedException("Authenticated user cannot update this classroom");
        }
    }

    void authorizeParentListing(final UUID parentId) {
        log.debug("Authorizing the listing of the kids of parent {}", parentId);
        if(! (AuthenticatedPrincipal.isAdmin() || AuthenticatedPrincipal.isSelf(PARENT, parentId))) {
            throw new AccessDeniedException("Authenticated user cannot list the kids of this parent");
        }
    }

    void authorizeClassroomListing(final UUID classroomId) {
        log.debug("Authorizing the listing of the kids of classroom {}", classroomId);
        if(! (AuthenticatedPrincipal.isAdmin() || this.worksWith(classroomId))) {
            throw new AccessDeniedException("Authenticated user cannot list the kids of this classroom");
        }
    }

}
