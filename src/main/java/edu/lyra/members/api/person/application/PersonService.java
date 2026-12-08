package edu.lyra.members.api.person.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.classroom.domain.ClassroomRepository;
import edu.lyra.members.api.exceptions.ParentHasKidsException;
import edu.lyra.members.api.exceptions.TeacherAssignedToClassroomException;
import edu.lyra.members.api.exceptions.TeacherAssignedToSchoolException;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.person.domain.PersonRepository;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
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

    private final PersonRepository      personRepository;
    private final StaffMemberRepository staffMemberRepository;
    private final ClassroomRepository   classroomRepository;
    private final KidRepository         kidRepository;
    private final PersonMapper          mapper;

    /**
     * Finds a person by id.
     *
     * @param id the person's id
     *
     * @return the person, if they exist
     */
    public Optional<PersonView> findById(final UUID id) {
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
        return this.personRepository.findById(id).map(person -> {
            person.setTeacher(true);
            this.personRepository.save(person);
            log.debug("Granted the teacher role to person {}", id);
            return true;
        }).orElse(false);
    }

    /**
     * Takes the parent role away from a person who has no kids.
     *
     * @param id the person's id
     *
     * @return {@code false} if there is no parent with that id
     */
    @Transactional
    public boolean revokeParentRole(final UUID id) {
        return this.personRepository.findByIdAndParentTrue(id).map(parent -> {
            final long kids = this.kidRepository.countByParentId(id);
            if(kids > 0) {
                log.debug("Parent {} still has kids; refusing to revoke the parent role", id);
                throw new ParentHasKidsException(
                        ("Parent %s still has %d kid(s) linked; remove or reassign them before revoking the parent " +
                         "role").formatted(id, kids));
            }
            parent.setParent(false);
            this.personRepository.save(parent);
            log.debug("Revoked the parent role from person {}", id);
            return true;
        }).orElse(false);
    }

    /**
     * Takes the teacher role away from a person assigned to no classroom and no school.
     *
     * @param id the person's id
     *
     * @return {@code false} if there is no teacher with that id
     */
    @Transactional
    public boolean revokeTeacherRole(final UUID id) {
        return this.personRepository.findByIdAndTeacherTrue(id).map(teacher -> {
            if(this.classroomRepository.existsByTutorIdOrTeacherIds(id)) {
                log.debug("Teacher {} is still referenced by a classroom; refusing to revoke the teacher role", id);
                throw new TeacherAssignedToClassroomException(
                        ("Teacher %s still tutors or teaches at least one classroom; unassign them before revoking " +
                         "the teacher role").formatted(id));
            }
            if(this.staffMemberRepository.existsById(id)) {
                log.debug("Teacher {} is still assigned to a school; refusing to revoke the teacher role", id);
                throw new TeacherAssignedToSchoolException(
                        "Teacher %s is still assigned to a school; remove them from it before revoking the teacher role"
                                .formatted(id));
            }
            teacher.setTeacher(false);
            this.personRepository.save(teacher);
            log.debug("Revoked the teacher role from person {}", id);
            return true;
        }).orElse(false);
    }

}
