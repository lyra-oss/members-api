package edu.lyra.members.api.person.application;

import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;

@Slf4j
class PersonPolicy {

    void authorizeAdministration() {
        log.debug("Authorizing the administration of persons");
        if(! AuthenticatedPrincipal.isAdmin()) {
            throw new AccessDeniedException("Authenticated user cannot administer persons");
        }
    }

}
