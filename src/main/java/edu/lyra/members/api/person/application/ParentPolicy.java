package edu.lyra.members.api.person.application;

import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.person.Role;
import edu.lyra.members.api.person.domain.Person;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;

@Slf4j
@RequiredArgsConstructor
class ParentPolicy {

    private final RoleRevocation roleRevocation;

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
        this.roleRevocation.verify(parent.getId(), Role.PARENT);
    }

    void authorizeRead(final Person parent) {
        log.debug("Authorizing the reading of parent {}", parent.getId());
        if(this.isNotAdminNorSelf(parent)) {
            throw new AccessDeniedException("Authenticated user cannot read this parent");
        }
    }

    void authorizeListing() {
        log.debug("Authorizing the listing of parents");
        if(! AuthenticatedPrincipal.isAdmin()) {
            throw new AccessDeniedException("Authenticated user cannot list parents");
        }
    }

}
