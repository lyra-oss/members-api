package edu.lyra.members.api.kid.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.AdultDirectory;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.kid.domain.Kid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.security.access.AccessDeniedException;

/**
 * Who may do what with a kid. An admin may do everything. Anyone else needs a relation to the kid:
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

    private final AdultDirectory adultDirectory;
    private final KidRoles       roles;

    private final KidAssociationsPolicy associations;

    void authorizeCreate(final UUID subject) {
        log.debug("Authorizing kid creation for subject {}", subject);
        if(! this.adultDirectory.lockIfParent(subject)) {
            throw new AccessDeniedException("Authenticated user cannot register this kid");
        }
    }

    void authorizeRead(final KidView kid) {
        log.debug("Authorizing the reading of kid {}", kid.id());
        final UUID    classroomId = kid.classroomId();
        final boolean mayRead     = AuthenticatedPrincipal.isAdmin() || this.roles.isOwnKid(kid.parentId()) ||
                                    classroomId != null && this.roles.worksWith(classroomId);
        if(! mayRead) {
            throw new AccessDeniedException("Authenticated user cannot read this kid");
        }
    }

    /**
     * Authorizes each kind of change on its own: only an admin changes the parent, moving needs the rights of an
     * enrollment, and anything else needs the right to edit the kid as they are now.
     */
    void authorizeUpdate(final Kid kid, final UpdateKidCommand command) {
        log.debug("Authorizing update of kid {}", kid.getId());
        if(AuthenticatedPrincipal.isAdmin()) {
            return;
        }
        if(change(command.parent(), kid.getParentId()).isPresent()) {
            throw new AccessDeniedException("Authenticated user cannot bind this kid to a different parent");
        }
        final Optional<UUID> destination = change(command.classroom(), kid.getClassroomId());
        destination.ifPresent(classroomId -> this.associations.authorizeEnrolment(kid, classroomId));
        final boolean mayEdit = this.roles.isOwnKid(kid.getParentId()) || this.roles.isTutorOf(kid.getClassroomId());
        if((command.editsDetails() || destination.isEmpty()) && ! mayEdit) {
            throw new AccessDeniedException("Authenticated user cannot update this kid");
        }
    }

    /** The id a kid would be linked to in place of the current one, if it is another. */
    private static Optional<UUID> change(final @Nullable UUID requested, final @Nullable UUID current) {
        return Optional.ofNullable(requested).filter(id -> ! id.equals(current));
    }

    void authorizeDelete(final Kid kid) {
        log.debug("Authorizing deletion of kid {}", kid.getId());
        if(! (AuthenticatedPrincipal.isAdmin() || this.roles.isOwnKid(kid.getParentId()))) {
            throw new AccessDeniedException("Authenticated user cannot delete this kid");
        }
    }

}
