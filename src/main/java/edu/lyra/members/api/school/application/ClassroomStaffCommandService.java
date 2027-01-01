package edu.lyra.members.api.school.application;

import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;

import edu.lyra.members.api.adult.AdultDirectory;
import edu.lyra.members.api.config.jpa.RetryOnConflict;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.config.security.SecurityEvents;
import edu.lyra.members.api.config.security.SecurityEvents.Held;
import edu.lyra.members.api.school.domain.Classroom;
import edu.lyra.members.api.school.domain.ClassroomRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;

import static edu.lyra.members.api.config.security.Permission.CLASSROOMS_UPDATE;

/**
 * Changes the tutor and the teaching staff of a classroom, whatever protocol the request arrived through.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Slf4j
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Transactional
@RetryOnConflict
public class ClassroomStaffCommandService {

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
    public boolean addTeacher(final UUID classroomId, final UUID teacherId) {
        AuthenticatedPrincipal.requirePermission(CLASSROOMS_UPDATE);
        return this.linkTeacher(classroomId, teacherId, (classroom, id) -> {
            if(classroom.getTeacherIds().add(id)) {
                SecurityEvents.granted(Held.CLASSROOM_TEACHER, id, classroomId);
            }
        });
    }

    /**
     * Makes a teacher of the classroom's school its tutor.
     *
     * @param classroomId the classroom's id
     * @param teacherId   the teacher's id
     *
     * @return {@code false} if there is no such classroom or teacher
     */
    public boolean setTutor(final UUID classroomId, final UUID teacherId) {
        AuthenticatedPrincipal.requirePermission(CLASSROOMS_UPDATE);
        return this.linkTeacher(classroomId, teacherId, (classroom, id) -> {
            SecurityEvents.passed(Held.TUTOR, classroom.getTutorId(), id, classroomId);
            classroom.setTutorId(id);
        });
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
     * Removes a teacher from a classroom's teaching staff. A tutor stays tutor.
     *
     * @param classroomId the classroom's id
     * @param teacherId   the teacher's id
     *
     * @return {@code false} if there is no such classroom or the teacher is not on its teaching staff
     */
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
        SecurityEvents.removed(Held.CLASSROOM_TEACHER, teacherId, classroomId);
        return true;
    }

    /**
     * Leaves a classroom without a tutor. Does nothing more if it has none.
     *
     * @param classroomId the classroom's id
     *
     * @return {@code false} if there is no such classroom
     */
    public boolean removeTutor(final UUID classroomId) {
        AuthenticatedPrincipal.requirePermission(CLASSROOMS_UPDATE);
        return this.classroomRepository.findById(classroomId).map(classroom -> {
            this.policy.authorizeUpdate(classroom);
            SecurityEvents.passed(Held.TUTOR, classroom.getTutorId(), null, classroomId);
            classroom.setTutorId(null);
            this.classroomRepository.save(classroom);
            log.debug("Removed the tutor of classroom {}", classroomId);
            return true;
        }).orElse(false);
    }

}
