package edu.lyra.members.api.adult.application;

import java.util.UUID;

import edu.lyra.members.api.adult.domain.AdultRepository;
import edu.lyra.members.api.config.jpa.RetryOnConflict;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.config.security.SecurityEvents;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;

import static edu.lyra.members.api.config.security.Permission.ADULTS_UPDATE;

/**
 * Changes the accounts of adults and their roles, whatever protocol the request arrived through.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Slf4j
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Transactional
@RetryOnConflict
public class AdultCommandService {

    private final AdultRepository adultRepository;
    private final RoleRevocation  roleRevocation;
    private final AdultPolicy     policy;

    /**
     * Makes an adult a parent. Does nothing more if they already are one.
     *
     * @param id the adult's id
     *
     * @return {@code false} if there is no such adult
     */
    public boolean grantParentRole(final UUID id) {
        AuthenticatedPrincipal.requirePermission(ADULTS_UPDATE);
        this.policy.authorizeAdministration();
        return this.grant(id, RoleFlag.PARENT);
    }

    /**
     * Makes an adult a teacher. Does nothing more if they already are one.
     *
     * @param id the adult's id
     *
     * @return {@code false} if there is no such adult
     */
    public boolean grantTeacherRole(final UUID id) {
        AuthenticatedPrincipal.requirePermission(ADULTS_UPDATE);
        this.policy.authorizeAdministration();
        return this.grant(id, RoleFlag.TEACHER);
    }

    /**
     * Takes the parent role away from an adult, unless something still depends on it: only an admin gives it back.
     * Does nothing more if they are not one.
     *
     * @param id the adult's id
     *
     * @return {@code false} if there is no such adult
     */
    public boolean revokeParentRole(final UUID id) {
        AuthenticatedPrincipal.requirePermission(ADULTS_UPDATE);
        this.policy.authorizeAdministration();
        return this.revoke(id, RoleFlag.PARENT);
    }

    /**
     * Takes the teacher role away from an adult, unless something still depends on it: only an admin gives it back.
     * Does nothing more if they are not one.
     *
     * @param id the adult's id
     *
     * @return {@code false} if there is no such adult
     */
    public boolean revokeTeacherRole(final UUID id) {
        AuthenticatedPrincipal.requirePermission(ADULTS_UPDATE);
        this.policy.authorizeAdministration();
        return this.revoke(id, RoleFlag.TEACHER);
    }

    private boolean grant(final UUID id, final RoleFlag role) {
        return this.adultRepository.findById(id).map(adult -> {
            if(! role.isHeldBy(adult)) {
                SecurityEvents.granted(role.held(), id);
            }
            role.set(adult, true);
            role.setRevoked(adult, false);
            this.adultRepository.save(adult);
            log.debug("Granted the {} role to adult {}", role.label(), id);
            return true;
        }).orElse(false);
    }

    private boolean revoke(final UUID id, final RoleFlag role) {
        return role.findForUpdate(this.adultRepository, id).map(holder -> {
            this.roleRevocation.verify(id, role.role());
            role.set(holder, false);
            role.setRevoked(holder, true);
            this.adultRepository.save(holder);
            log.debug("Revoked the {} role from adult {}", role.label(), id);
            SecurityEvents.removed(role.held(), id);
            return true;
        }).orElseGet(() -> this.adultRepository.existsById(id));
    }

}
