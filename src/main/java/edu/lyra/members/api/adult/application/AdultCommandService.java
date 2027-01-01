package edu.lyra.members.api.adult.application;

import java.util.UUID;

import edu.lyra.members.api.adult.Role;
import edu.lyra.members.api.adult.domain.AdultRepository;
import edu.lyra.members.api.config.jpa.RetryOnConflict;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.config.security.SecurityEvents;
import edu.lyra.members.api.config.security.SecurityEvents.Held;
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
        return this.adultRepository.findById(id).map(adult -> {
            if(! adult.isParent()) {
                SecurityEvents.granted(Held.PARENT, id);
            }
            adult.setParent(true);
            adult.setParentRevoked(false);
            this.adultRepository.save(adult);
            log.debug("Granted the parent role to adult {}", id);
            return true;
        }).orElse(false);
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
        return this.adultRepository.findById(id).map(adult -> {
            if(! adult.isTeacher()) {
                SecurityEvents.granted(Held.TEACHER, id);
            }
            adult.setTeacher(true);
            adult.setTeacherRevoked(false);
            this.adultRepository.save(adult);
            log.debug("Granted the teacher role to adult {}", id);
            return true;
        }).orElse(false);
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
        return this.adultRepository.findParentForUpdate(id).map(parent -> {
            this.roleRevocation.verify(id, Role.PARENT);
            parent.setParent(false);
            parent.setParentRevoked(true);
            this.adultRepository.save(parent);
            log.debug("Revoked the parent role from adult {}", id);
            SecurityEvents.removed(Held.PARENT, id);
            return true;
        }).orElseGet(() -> this.adultRepository.existsById(id));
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
        return this.adultRepository.findTeacherForUpdate(id).map(teacher -> {
            this.roleRevocation.verify(id, Role.TEACHER);
            teacher.setTeacher(false);
            teacher.setTeacherRevoked(true);
            this.adultRepository.save(teacher);
            log.debug("Revoked the teacher role from adult {}", id);
            SecurityEvents.removed(Held.TEACHER, id);
            return true;
        }).orElseGet(() -> this.adultRepository.existsById(id));
    }

}
