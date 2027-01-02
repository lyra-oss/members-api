package edu.lyra.members.api.adult.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.adult.domain.AdultRepository;
import edu.lyra.members.api.config.jpa.RetryOnConflict;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import static edu.lyra.members.api.config.security.Permission.PARENTS_CREATE;
import static edu.lyra.members.api.config.security.Permission.PARENTS_DELETE;
import static edu.lyra.members.api.config.security.Permission.PARENTS_UPDATE;

/**
 * Changes parents, whatever protocol the request arrived through.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Slf4j
@Validated
@Transactional
@RetryOnConflict
public class ParentCommandService {

    private final RoleHolders  parents;
    private final ParentPolicy policy;

    ParentCommandService(
            final AdultRepository adultRepository,
            final AdultMapper mapper,
            final ParentPolicy policy
    ) {
        this.parents = new RoleHolders(RoleFlag.PARENT, adultRepository, mapper);
        this.policy  = policy;
    }

    /**
     * Registers the authenticated caller as a parent, keeping their identity if they already have an account. Whoever
     * lost the role to an admin cannot take it back like this.
     *
     * @param command the caller's data
     *
     * @return the new parent
     */
    public AdultView register(final @Valid RegisterAdultCommand command) {
        AuthenticatedPrincipal.requirePermission(PARENTS_CREATE);
        final Adult adult = this.parents.candidate(command);
        this.policy.authorizeRegistration(adult);
        final AdultView parent = this.parents.give(adult);
        log.debug("Created parent {}", parent.id());
        return parent;
    }

    /**
     * Updates a parent's identity.
     *
     * @param id      the parent's id
     * @param command the changes
     *
     * @return the updated parent, if there is one
     */
    public Optional<AdultView> update(final UUID id, final @Valid UpdateAdultCommand command) {
        AuthenticatedPrincipal.requirePermission(PARENTS_UPDATE);
        return this.parents.find(id).map(parent -> {
            this.policy.authorizeUpdate(parent);
            return this.parents.update(parent, command);
        });
    }

    /**
     * Removes the parent role; the account itself is kept. If an admin does it, only an admin gives the role back.
     *
     * @param id the parent's id
     *
     * @return {@code false} if there is no parent with that id
     */
    public boolean delete(final UUID id) {
        AuthenticatedPrincipal.requirePermission(PARENTS_DELETE);
        return this.parents.findForRemoval(id).map(parent -> {
            this.policy.authorizeDelete(parent);
            this.parents.remove(parent);
            return true;
        }).orElse(false);
    }

}
