package edu.lyra.members.api.person.application;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import edu.lyra.members.api.classroom.domain.Classroom;
import edu.lyra.members.api.classroom.domain.ClassroomRepository;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.person.domain.Person;
import edu.lyra.members.api.person.domain.PersonRepository;
import edu.lyra.members.api.school.domain.SchoolRepository;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages teachers, whatever protocol the request arrived through.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Slf4j
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Transactional(readOnly = true)
public class TeacherService {

    private final PersonRepository      personRepository;
    private final SchoolRepository      schoolRepository;
    private final StaffMemberRepository staffMemberRepository;
    private final ClassroomRepository   classroomRepository;
    private final PersonMapper          mapper;
    private final TeacherPolicy         policy;

    /**
     * Finds a teacher by id.
     *
     * @param id the teacher's id
     *
     * @return the teacher, if there is one
     */
    public Optional<PersonView> findById(final UUID id) {
        return this.personRepository.findByIdAndTeacherTrue(id).map(this.mapper::toView);
    }

    /**
     * Lists teachers.
     *
     * @param pageable the requested page
     *
     * @return the page of teachers
     */
    public Page<PersonView> findAll(final Pageable pageable) {
        return this.personRepository.findTeachers(pageable).map(this.mapper::toView);
    }

    /**
     * Registers the authenticated caller as a teacher, keeping their identity if they already have an account.
     *
     * @param command the caller's data
     *
     * @return the new teacher
     */
    @Transactional
    public PersonView register(final RegisterPersonCommand command) {
        final UUID subject = AuthenticatedPrincipal.requireCurrentId();
        final Person person = this.personRepository.findById(subject).orElseGet(() -> {
            final Person newPerson = this.mapper.toEntity(command);
            newPerson.setId(subject);
            return newPerson;
        });
        if(person.isTeacher()) {
            throw new DuplicateKeyException("Person %s is already registered as a teacher".formatted(subject));
        }
        person.setTeacher(true);
        final Person saved = this.personRepository.save(person);
        log.debug("Created teacher {}", saved.getId());
        return this.mapper.toView(saved);
    }

    /**
     * Updates a teacher's identity.
     *
     * @param id      the teacher's id
     * @param command the changes
     *
     * @return the updated teacher, if there is one
     */
    @Transactional
    public Optional<PersonView> update(final UUID id, final UpdatePersonCommand command) {
        return this.personRepository.findByIdAndTeacherTrue(id).map(teacher -> {
            this.policy.authorizeUpdate(teacher);
            this.mapper.update(command, teacher);
            return this.mapper.toView(this.personRepository.save(teacher));
        });
    }

    /**
     * Removes the teacher role; the account itself is kept.
     *
     * @param id the teacher's id
     *
     * @return {@code false} if there is no teacher with that id
     */
    @Transactional
    public boolean delete(final UUID id) {
        final Optional<Person> found = this.personRepository.findByIdAndTeacherTrue(id);
        if(found.isEmpty()) {
            return false;
        }
        final Person teacher = found.get();
        this.policy.authorizeDelete(teacher);
        teacher.setTeacher(false);
        this.personRepository.save(teacher);
        return true;
    }

    /**
     * Lists the teachers working at a school.
     *
     * @param schoolId the school's id
     * @param pageable the requested page
     *
     * @return the page of teachers, or empty if there is no such school
     */
    public Optional<Page<PersonView>> findBySchool(final UUID schoolId, final Pageable pageable) {
        if(! this.schoolRepository.existsById(schoolId)) {
            return Optional.empty();
        }
        final Set<UUID> teacherIds = this.staffMemberRepository.findTeacherIdsBySchoolId(schoolId);
        return Optional.of(this.personRepository.findTeachersByIdIn(teacherIds, pageable).map(this.mapper::toView));
    }

    /**
     * Lists a classroom's teaching staff.
     *
     * @param classroomId the classroom's id
     * @param pageable    the requested page
     *
     * @return the page of teachers, or empty if there is no such classroom
     */
    public Optional<Page<PersonView>> findByClassroom(final UUID classroomId, final Pageable pageable) {
        return this.classroomRepository.findById(classroomId).map(
                classroom -> this.personRepository.findTeachersByIdIn(classroom.getTeacherIds(), pageable)
                                                  .map(this.mapper::toView));
    }

    /**
     * Finds a classroom's tutor.
     *
     * @param classroomId the classroom's id
     *
     * @return the tutor, if the classroom exists and has one
     */
    public Optional<PersonView> findTutorOf(final UUID classroomId) {
        return this.classroomRepository.findById(classroomId).map(Classroom::getTutorId)
                                       .flatMap(this.personRepository::findByIdAndTeacherTrue).map(this.mapper::toView);
    }

}
