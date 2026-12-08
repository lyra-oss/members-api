package edu.lyra.members.api.person.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.person.Role;
import edu.lyra.members.api.person.domain.PersonRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

/**
 * Looks people up and grants or revokes their roles.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Slf4j
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Transactional(readOnly = true)
public class PersonService {

    private final PersonRepository personRepository;
    private final PersonMapper     mapper;
    private final RoleRevocation   roleRevocation;
    private final PersonPolicy     policy;

    /**
     * Finds a person by id.
     *
     * @param id the person's id
     *
     * @return the person, if they exist
     */
    public Optional<PersonView> findById(final UUID id) {
        this.policy.authorizeAdministration();
        return this.personRepository.findById(id).map(this.mapper::toView);
    }

    /**
     * Lists persons.
     *
     * @param pageable the requested page
     *
     * @return the page of persons
     */
    public Page<PersonView> findAll(final Pageable pageable) {
        this.policy.authorizeAdministration();
        return this.personRepository.findAll(pageable).map(this.mapper::toView);
    }

    /**
     * Makes a person a parent. Does nothing more if they already are one.
     *
     * @param id the person's id
     *
     * @return {@code false} if there is no such person
     */
    @Transactional
    public boolean grantParentRole(final UUID id) {
        this.policy.authorizeAdministration();
        return this.personRepository.findById(id).map(person -> {
            person.setParent(true);
            this.personRepository.save(person);
            log.debug("Granted the parent role to person {}", id);
            return true;
        }).orElse(false);
    }

    /**
     * Makes a person a teacher. Does nothing more if they already are one.
     *
     * @param id the person's id
     *
     * @return {@code false} if there is no such person
     */
    @Transactional
    public boolean grantTeacherRole(final UUID id) {
        this.policy.authorizeAdministration();
        return this.personRepository.findById(id).map(person -> {
            person.setTeacher(true);
            this.personRepository.save(person);
            log.debug("Granted the teacher role to person {}", id);
            return true;
        }).orElse(false);
    }

    /**
     * Takes the parent role away from a person, unless something still depends on it.
     *
     * @param id the person's id
     *
     * @return {@code false} if there is no parent with that id
     */
    @Transactional
    public boolean revokeParentRole(final UUID id) {
        this.policy.authorizeAdministration();
        return this.personRepository.findByIdAndParentTrue(id).map(parent -> {
            this.roleRevocation.verify(id, Role.PARENT);
            parent.setParent(false);
            this.personRepository.save(parent);
            log.debug("Revoked the parent role from person {}", id);
            return true;
        }).orElse(false);
    }

    /**
     * Takes the teacher role away from a person, unless something still depends on it.
     *
     * @param id the person's id
     *
     * @return {@code false} if there is no teacher with that id
     */
    @Transactional
    public boolean revokeTeacherRole(final UUID id) {
        this.policy.authorizeAdministration();
        return this.personRepository.findByIdAndTeacherTrue(id).map(teacher -> {
            this.roleRevocation.verify(id, Role.TEACHER);
            teacher.setTeacher(false);
            this.personRepository.save(teacher);
            log.debug("Revoked the teacher role from person {}", id);
            return true;
        }).orElse(false);
    }

}
