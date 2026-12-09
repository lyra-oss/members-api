package edu.lyra.members.api.kid.application;

import java.util.UUID;

import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.kid.domain.Kid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;

/**
 * Who may link a kid to a parent or a classroom, and who may list the kids of one. An admin may do everything.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Slf4j
@RequiredArgsConstructor
class KidAssociationsPolicy {

    private final KidRoles roles;

    /**
     * Moving a kid takes rights over the classroom they join and over the one they leave, if any.
     */
    void authorizeEnrolment(final Kid kid, final UUID classroomId) {
        log.debug("Authorizing the enrolment of kid {} into classroom {}", kid.getId(), classroomId);
        final UUID    current = kid.getClassroomId();
        final boolean mayMove = AuthenticatedPrincipal.isAdmin() ||
                                this.roles.managesRosterOf(classroomId) &&
                                (current == null || this.roles.managesRosterOf(current));
        if(! mayMove) {
            throw new AccessDeniedException("Authenticated user cannot enroll this kid into this classroom");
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
        final boolean mayClaim  = AuthenticatedPrincipal.isSelf(KidRoles.PARENT, parentId) && claimable &&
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
        if(! (AuthenticatedPrincipal.isAdmin() || this.roles.managesRosterOf(classroomId))) {
            throw new AccessDeniedException("Authenticated user cannot update this classroom");
        }
    }

    void authorizeParentListing(final UUID parentId) {
        log.debug("Authorizing the listing of the kids of parent {}", parentId);
        if(! (AuthenticatedPrincipal.isAdmin() || AuthenticatedPrincipal.isSelf(KidRoles.PARENT, parentId))) {
            throw new AccessDeniedException("Authenticated user cannot list the kids of this parent");
        }
    }

    void authorizeClassroomListing(final UUID classroomId) {
        log.debug("Authorizing the listing of the kids of classroom {}", classroomId);
        if(! (AuthenticatedPrincipal.isAdmin() || this.roles.worksWith(classroomId))) {
            throw new AccessDeniedException("Authenticated user cannot list the kids of this classroom");
        }
    }

}
