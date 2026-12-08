package edu.lyra.members.api.school.application;

import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;

import edu.lyra.members.api.exceptions.UnresolvableReferenceException;
import edu.lyra.members.api.person.PersonDirectory;
import edu.lyra.members.api.person.PersonSummary;
import edu.lyra.members.api.school.domain.Classroom;
import edu.lyra.members.api.school.domain.ClassroomRepository;
import edu.lyra.members.api.school.domain.School;
import edu.lyra.members.api.school.domain.SchoolRepository;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import edu.lyra.members.api.school.exceptions.SchoolMismatchException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages classrooms, their teaching staff and their roster, whatever protocol the request arrived through.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Slf4j
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Transactional(readOnly = true)
public class ClassroomService {

    private final ClassroomRepository   classroomRepository;
    private final SchoolRepository      schoolRepository;
    private final PersonDirectory       personDirectory;
    private final StaffMemberRepository staffMemberRepository;
    private final ClassroomMapper       mapper;
    private final ClassroomPolicy       policy;

    /**
     * Finds a classroom by id.
     *
     * @param id the classroom's id
     *
     * @return the classroom, if it exists
     */
    public Optional<ClassroomView> findById(final UUID id) {
        return this.classroomRepository.findById(id).map(this.mapper::toView);
    }

    /**
     * Lists classrooms.
     *
     * @param pageable the requested page
     *
     * @return the page of classrooms
     */
    public Page<ClassroomView> findAll(final Pageable pageable) {
        return this.classroomRepository.findAll(pageable).map(this.mapper::toView);
    }

    /**
     * Lists a school's classrooms.
     *
     * @param schoolId the school's id
     * @param pageable the requested page
     *
     * @return the page of classrooms, or empty if there is no such school
     */
    public Optional<Page<ClassroomView>> findBySchool(final UUID schoolId, final Pageable pageable) {
        if(! this.schoolRepository.existsById(schoolId)) {
            return Optional.empty();
        }
        return Optional.of(this.classroomRepository.findBySchoolIdOrderByCourseAscGroupAsc(schoolId, pageable)
                                                   .map(this.mapper::toView));
    }

    /**
     * Creates a classroom in a school, optionally with a tutor from its staff.
     *
     * @param command the new classroom's data
     *
     * @return the created classroom
     */
    @Transactional
    public ClassroomView create(final CreateClassroomCommand command) {
        final School school = this.schoolRepository.findById(command.school()).orElseThrow(
                () -> new UnresolvableReferenceException("No school found with id " + command.school()));
        this.policy.authorizeCreate(school);
        final UUID tutorId = command.tutor();
        if(tutorId != null) {
            this.verifyTutor(school, tutorId);
        }
        final Classroom classroom = this.mapper.toEntity(command);
        classroom.setSchool(school);
        classroom.setTutorId(tutorId);
        final Classroom saved = this.classroomRepository.save(classroom);
        log.debug("Created classroom {} at school {}", saved.getId(), school.getId());
        return this.mapper.toView(saved);
    }

    private void verifyTutor(final School school, final UUID tutorId) {
        if(! this.personDirectory.lockIfTeacher(tutorId)) {
            throw new UnresolvableReferenceException("No teacher found with id " + tutorId);
        }
        this.verifySchoolMembership(school, tutorId);
    }

    private void verifySchoolMembership(final School school, final UUID teacherId) {
        final boolean member = this.staffMemberRepository.findForShare(teacherId)
                .map(staffMember -> school.getId().equals(staffMember.getSchool().getId())).orElse(false);
        if(! member) {
            throw new SchoolMismatchException(
                    "Teacher %s does not belong to the classroom's school".formatted(teacherId));
        }
    }

    /**
     * Updates a classroom's course and group.
     *
     * @param id      the classroom's id
     * @param command the changes
     *
     * @return the updated classroom, if it exists
     */
    @Transactional
    public Optional<ClassroomView> update(final UUID id, final UpdateClassroomCommand command) {
        return this.classroomRepository.findById(id).map(classroom -> {
            this.policy.authorizeUpdate(classroom);
            this.mapper.update(command, classroom);
            return this.mapper.toView(this.classroomRepository.save(classroom));
        });
    }

    /**
     * Deletes a classroom that has no kids.
     *
     * @param id the classroom's id
     *
     * @return {@code false} if there is no such classroom
     */
    @Transactional
    public boolean delete(final UUID id) {
        final Optional<Classroom> found = this.classroomRepository.findForUpdate(id);
        if(found.isEmpty()) {
            return false;
        }
        final Classroom classroom = found.get();
        this.policy.authorizeDelete(classroom);
        this.classroomRepository.delete(classroom);
        return true;
    }

    /**
     * Adds a teacher of the classroom's school to its teaching staff.
     *
     * @param classroomId the classroom's id
     * @param teacherId   the teacher's id
     *
     * @return {@code false} if there is no such classroom or teacher
     */
    @Transactional
    public boolean addTeacher(final UUID classroomId, final UUID teacherId) {
        return this.linkTeacher(classroomId, teacherId, (classroom, id) -> classroom.getTeacherIds().add(id));
    }

    private boolean linkTeacher(
            final UUID classroomId,
            final UUID teacherId,
            final BiConsumer<Classroom, UUID> link
    ) {
        final Optional<Classroom> classroom = this.classroomRepository.findById(classroomId);
        if(classroom.isEmpty() || ! this.personDirectory.lockIfTeacher(teacherId)) {
            return false;
        }
        this.policy.authorizeUpdate(classroom.get());
        this.verifySchoolMembership(classroom.get().getSchool(), teacherId);
        link.accept(classroom.get(), teacherId);
        this.classroomRepository.save(classroom.get());
        return true;
    }

    /**
     * Makes a teacher of the classroom's school its tutor.
     *
     * @param classroomId the classroom's id
     * @param teacherId   the teacher's id
     *
     * @return {@code false} if there is no such classroom or teacher
     */
    @Transactional
    public boolean setTutor(final UUID classroomId, final UUID teacherId) {
        return this.linkTeacher(classroomId, teacherId, Classroom::setTutorId);
    }

    /**
     * Lists a classroom's teaching staff.
     *
     * @param classroomId the classroom's id
     * @param pageable    the requested page
     *
     * @return the page of teachers, or empty if there is no such classroom
     */
    public Optional<Page<PersonSummary>> findTeachers(final UUID classroomId, final Pageable pageable) {
        return this.classroomRepository.findById(classroomId).map(
                classroom -> this.personDirectory.findTeachers(classroom.getTeacherIds(), pageable));
    }

    /**
     * Removes a teacher from a classroom's teaching staff. A tutor stays tutor.
     *
     * @param classroomId the classroom's id
     * @param teacherId   the teacher's id
     *
     * @return {@code false} if there is no such classroom or the teacher is not on its teaching staff
     */
    @Transactional
    public boolean removeTeacher(final UUID classroomId, final UUID teacherId) {
        final Optional<Classroom> found = this.classroomRepository.findById(classroomId)
                .filter(classroom -> classroom.getTeacherIds().contains(teacherId));
        if(found.isEmpty()) {
            return false;
        }
        final Classroom classroom = found.get();
        this.policy.authorizeUpdate(classroom);
        classroom.getTeacherIds().remove(teacherId);
        this.classroomRepository.save(classroom);
        log.debug("Removed teacher {} from classroom {}", teacherId, classroomId);
        return true;
    }

    /**
     * Leaves a classroom without a tutor.
     *
     * @param classroomId the classroom's id
     *
     * @return {@code false} if there is no such classroom or it has no tutor
     */
    @Transactional
    public boolean removeTutor(final UUID classroomId) {
        final Optional<Classroom> found = this.classroomRepository.findById(classroomId)
                .filter(classroom -> classroom.getTutorId() != null);
        if(found.isEmpty()) {
            return false;
        }
        final Classroom classroom = found.get();
        this.policy.authorizeUpdate(classroom);
        classroom.setTutorId(null);
        this.classroomRepository.save(classroom);
        log.debug("Removed the tutor of classroom {}", classroomId);
        return true;
    }

}
