package edu.lyra.members.api.adult.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.Role;
import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.adult.domain.AdultRepository;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

import static edu.lyra.members.api.config.security.Permission.ADULTS_READ;
import static edu.lyra.members.api.config.security.Permission.ADULTS_UPDATE;

/**
 * Looks people up and grants or revokes their roles.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Slf4j
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Transactional(readOnly = true)
public class AdultService {

    private final AdultRepository adultRepository;
    private final AdultMapper     mapper;
    private final RoleRevocation  roleRevocation;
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
        return this.adultRepository.findById(id).map(this.mapper::toView);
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
        return this.adultRepository.findAll(Adult.ORDER.of(pageable)).map(this.mapper::toView);
    }

    /**
     * Makes an adult a parent. Does nothing more if they already are one.
     *
     * @param id the adult's id
     *
     * @return {@code false} if there is no such adult
     */
    @Transactional
    public boolean grantParentRole(final UUID id) {
        AuthenticatedPrincipal.requirePermission(ADULTS_UPDATE);
        this.policy.authorizeAdministration();
        return this.adultRepository.findById(id).map(adult -> {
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
    @Transactional
    public boolean grantTeacherRole(final UUID id) {
        AuthenticatedPrincipal.requirePermission(ADULTS_UPDATE);
        this.policy.authorizeAdministration();
        return this.adultRepository.findById(id).map(adult -> {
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
    @Transactional
    public boolean revokeParentRole(final UUID id) {
        AuthenticatedPrincipal.requirePermission(ADULTS_UPDATE);
        this.policy.authorizeAdministration();
        return this.adultRepository.findParentForUpdate(id).map(parent -> {
            this.roleRevocation.verify(id, Role.PARENT);
            parent.setParent(false);
            parent.setParentRevoked(true);
            this.adultRepository.save(parent);
            log.debug("Revoked the parent role from adult {}", id);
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
    @Transactional
    public boolean revokeTeacherRole(final UUID id) {
        AuthenticatedPrincipal.requirePermission(ADULTS_UPDATE);
        this.policy.authorizeAdministration();
        return this.adultRepository.findTeacherForUpdate(id).map(teacher -> {
            this.roleRevocation.verify(id, Role.TEACHER);
            teacher.setTeacher(false);
            teacher.setTeacherRevoked(true);
            this.adultRepository.save(teacher);
            log.debug("Revoked the teacher role from adult {}", id);
            return true;
        }).orElseGet(() -> this.adultRepository.existsById(id));
    }

}
