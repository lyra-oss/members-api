package edu.lyra.members.api.adult.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.config.jpa.RetryOnConflict;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

import static edu.lyra.members.api.config.security.Permission.ADULTS_READ;

/**
 * Reads the accounts of adults and their roles, whatever protocol the request arrived through.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Transactional(readOnly = true)
@RetryOnConflict
public class AdultQueryService {

    private final AdultViewRepository views;
    private final AdultPolicy     policy;

    /**
     * Finds an adult by id.
     *
     * @param id the adult's id
     *
     * @return the adult, if they exist
     */
    public Optional<AdultView> findById(final UUID id) {
        AuthenticatedPrincipal.requirePermission(ADULTS_READ);
        this.policy.authorizeAdministration();
        return this.views.findById(id);
    }

    /**
     * Lists adults.
     *
     * @param pageable the requested page
     *
     * @return the page of adults
     */
    public Page<AdultView> findAll(final Pageable pageable) {
        AuthenticatedPrincipal.requirePermission(ADULTS_READ);
        this.policy.authorizeAdministration();
        return Adult.ORDER.page(pageable, this.views::findAll);
    }

}
