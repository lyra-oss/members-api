package edu.lyra.members.api.person.application;

import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.exceptions.ParentHasKidsException;
import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.person.domain.Person;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;

@Slf4j
@RequiredArgsConstructor
class ParentPolicy {

    private final KidRepository kidRepository;

    void authorizeUpdate(final Person parent) {
        log.debug("Authorizing update of parent {}", parent.getId());
        if(this.isNotAdminNorSelf(parent)) {
            throw new AccessDeniedException("Authenticated user cannot update this parent");
        }
    }

    private boolean isNotAdminNorSelf(final Person parent) {
        return ! (AuthenticatedPrincipal.isAdmin() || this.isSelf(parent));
    }

    private boolean isSelf(final Person parent) {
        return AuthenticatedPrincipal.isSelf("parent", parent.getId());
    }

    void authorizeDelete(final Person parent) {
        log.debug("Authorizing deletion of parent {}", parent.getId());
        if(this.isNotAdminNorSelf(parent)) {
            throw new AccessDeniedException("Authenticated user cannot delete this parent");
        }
        final long kids = this.kidRepository.countByParentId(parent.getId());
        if(kids > 0) {
            //@formatter:off
            throw new ParentHasKidsException(
                    "Parent %s still has %d kid(s) linked; remove or reassign them before deleting this parent"
                            .formatted(parent.getId(), kids));
            //@formatter:on
        }
    }

    void authorizeKidBinding(final Person parent, final Kid kid) {
        log.debug("Authorizing binding of kid {} to parent {}", kid.getId(), parent.getId());
        if(AuthenticatedPrincipal.isAdmin()) {
            return;
        }
        if(this.isSelf(parent) && this.wasCreatedByCurrentPrincipal(kid)) {
            return;
        }
        throw new AccessDeniedException("Authenticated user cannot bind this kid to this parent");
    }

    private boolean wasCreatedByCurrentPrincipal(final Kid kid) {
        return AuthenticatedPrincipal.currentId().map(id -> id.toString().equals(kid.getCreatedBy())).orElse(false);
    }

}
