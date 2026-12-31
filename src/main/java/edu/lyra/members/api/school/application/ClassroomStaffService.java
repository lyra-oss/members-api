package edu.lyra.members.api.school.application;

import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;

import edu.lyra.members.api.adult.AdultDirectory;
import edu.lyra.members.api.adult.AdultSummary;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.school.domain.Classroom;
import edu.lyra.members.api.school.domain.ClassroomRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

import static edu.lyra.members.api.config.security.Permission.CLASSROOMS_READ;
import static edu.lyra.members.api.config.security.Permission.CLASSROOMS_UPDATE;
import static edu.lyra.members.api.config.security.Permission.TEACHERS_READ;

/**
 * Manages the teaching staff of classrooms: who teaches in them and who is their tutor.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Slf4j
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Transactional(readOnly = true)
public class ClassroomStaffService {

    private final ClassroomRepository classroomRepository;
    private final AdultDirectory      adultDirectory;
    private final SchoolStaffCheck    staffCheck;
    private final ClassroomPolicy     policy;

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
        AuthenticatedPrincipal.requirePermission(CLASSROOMS_UPDATE);
        return this.linkTeacher(classroomId, teacherId, (classroom, id) -> classroom.getTeacherIds().add(id));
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
        AuthenticatedPrincipal.requirePermission(CLASSROOMS_UPDATE);
        return this.linkTeacher(classroomId, teacherId, Classroom::setTutorId);
    }

    private boolean linkTeacher(
            final UUID classroomId,
            final UUID teacherId,
            final BiConsumer<Classroom, UUID> link
    ) {
        final Optional<Classroom> classroom = this.classroomRepository.findById(classroomId);
        if(classroom.isEmpty() || ! this.adultDirectory.lockIfTeacher(teacherId)) {
            return false;
        }
        this.policy.authorizeUpdate(classroom.get());
        this.staffCheck.verifyMember(classroom.get().getSchool(), teacherId);
        link.accept(classroom.get(), teacherId);
        this.classroomRepository.save(classroom.get());
        return true;
    }

    /**
     * Lists a classroom's teaching staff.
     *
     * @param classroomId the classroom's id
     * @param pageable    the requested page
     *
     * @return the page of teachers, or empty if there is no such classroom
     */
    public Optional<Page<AdultSummary>> findTeachers(final UUID classroomId, final Pageable pageable) {
        AuthenticatedPrincipal.requirePermission(CLASSROOMS_READ, TEACHERS_READ);
        return this.classroomRepository.findById(classroomId)
                                       .filter(classroom -> AuthenticatedPrincipal.mayRead(
                                               classroom.getSchool().getId()))
                                       .map(classroom -> this.adultDirectory.findTeachers(classroom.getTeacherIds(),
                                                                                          pageable));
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
        AuthenticatedPrincipal.requirePermission(CLASSROOMS_UPDATE);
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
     * Leaves a classroom without a tutor. Does nothing more if it has none.
     *
     * @param classroomId the classroom's id
     *
     * @return {@code false} if there is no such classroom
     */
    @Transactional
    public boolean removeTutor(final UUID classroomId) {
        AuthenticatedPrincipal.requirePermission(CLASSROOMS_UPDATE);
        return this.classroomRepository.findById(classroomId).map(classroom -> {
            this.policy.authorizeUpdate(classroom);
            classroom.setTutorId(null);
            this.classroomRepository.save(classroom);
            log.debug("Removed the tutor of classroom {}", classroomId);
            return true;
        }).orElse(false);
    }

}
