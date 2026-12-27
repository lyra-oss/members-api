package edu.lyra.members.api.adult.application;

import edu.lyra.members.api.adult.Role;
import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;

@Slf4j
@RequiredArgsConstructor
class ParentPolicy {

    private final RoleRevocation roleRevocation;

    void authorizeRegistration(final Adult adult) {
        log.debug("Authorizing the registration of adult {} as a parent", adult.getId());
        if(adult.isParentRevoked()) {
            throw new AccessDeniedException("An admin removed the parent role: only an admin gives it back");
        }
    }

    void authorizeUpdate(final Adult parent) {
        log.debug("Authorizing update of parent {}", parent.getId());
        if(this.isNotAdminNorSelf(parent)) {
            throw new AccessDeniedException("Authenticated user cannot update this parent");
        }
    }

    private boolean isNotAdminNorSelf(final Adult parent) {
        return ! (AuthenticatedPrincipal.isAdmin() || AuthenticatedPrincipal.isSelf(parent.getId()));
    }

    void authorizeDelete(final Adult parent) {
        log.debug("Authorizing deletion of parent {}", parent.getId());
        if(this.isNotAdminNorSelf(parent)) {
            throw new AccessDeniedException("Authenticated user cannot delete this parent");
        }
        this.roleRevocation.verify(parent.getId(), Role.PARENT);
    }

    void authorizeRead(final Adult parent) {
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
