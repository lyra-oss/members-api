package edu.lyra.members.api.adult.application;

import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;

@Slf4j
class AdultPolicy {

    void authorizeAdministration() {
        log.debug("Authorizing the administration of adults");
        if(! AuthenticatedPrincipal.isAdmin()) {
            throw new AccessDeniedException("Authenticated user cannot administer adults");
        }
    }

}
