package edu.lyra.members.api.kid.application;

import java.util.UUID;

import edu.lyra.members.api.adult.AdultDirectory;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.kid.domain.Kid;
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

    private final AdultDirectory        adultDirectory;
    private final KidRoles              roles;
    private final KidAssociationsPolicy associations;

    void authorizeCreate(final UUID subject) {
        log.debug("Authorizing kid creation for subject {}", subject);
        if(! (AuthenticatedPrincipal.hasRole(KidRoles.PARENT) && this.adultDirectory.lockIfParent(subject))) {
            throw new AccessDeniedException("Authenticated user cannot register this kid");
        }
    }

    void authorizeRead(final Kid kid) {
        log.debug("Authorizing the reading of kid {}", kid.getId());
        final UUID    classroomId = kid.getClassroomId();
        final boolean mayRead     = AuthenticatedPrincipal.isAdmin() || this.roles.isOwnKid(kid) ||
                                    classroomId != null && this.roles.worksWith(classroomId);
        if(! mayRead) {
            throw new AccessDeniedException("Authenticated user cannot read this kid");
        }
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
            this.associations.authorizeEnrolment(kid, command.classroom());
        }
        final boolean mayEdit = this.roles.isOwnKid(kid) || this.roles.isTutorOf(kid.getClassroomId());
        if((command.editsDetails() || ! moves) && ! mayEdit) {
            throw new AccessDeniedException("Authenticated user cannot update this kid");
        }
    }

    private static boolean isChange(final UUID requested, final UUID current) {
        return requested != null && ! requested.equals(current);
    }

    void authorizeDelete(final Kid kid) {
        log.debug("Authorizing deletion of kid {}", kid.getId());
        if(! (AuthenticatedPrincipal.isAdmin() || this.roles.isOwnKid(kid))) {
            throw new AccessDeniedException("Authenticated user cannot delete this kid");
        }
    }

}
