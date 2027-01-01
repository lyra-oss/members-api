package edu.lyra.members.api.school.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.AdultDirectory;
import edu.lyra.members.api.config.jpa.RetryOnConflict;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.config.security.SecurityEvents;
import edu.lyra.members.api.config.security.SecurityEvents.Deleted;
import edu.lyra.members.api.config.security.SecurityEvents.Held;
import edu.lyra.members.api.exceptions.UnresolvableReferenceException;
import edu.lyra.members.api.school.domain.Classroom;
import edu.lyra.members.api.school.domain.ClassroomRepository;
import edu.lyra.members.api.school.domain.School;
import edu.lyra.members.api.school.domain.SchoolRepository;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import static edu.lyra.members.api.config.security.Permission.CLASSROOMS_CREATE;
import static edu.lyra.members.api.config.security.Permission.CLASSROOMS_DELETE;
import static edu.lyra.members.api.config.security.Permission.CLASSROOMS_UPDATE;

/**
 * Changes classrooms, whatever protocol the request arrived through.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Slf4j
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Validated
@Transactional
@RetryOnConflict
public class ClassroomCommandService {

    private final ClassroomRepository classroomRepository;
    private final SchoolRepository    schoolRepository;
    private final AdultDirectory      adultDirectory;
    private final SchoolStaffCheck    staffCheck;
    private final ClassroomMapper     mapper;
    private final ClassroomPolicy     policy;

    /**
     * Creates a classroom in a school, optionally with a tutor from its staff.
     *
     * @param command the new classroom's data
     *
     * @return the created classroom
     */
    public ClassroomView create(final @Valid CreateClassroomCommand command) {
        AuthenticatedPrincipal.requirePermission(CLASSROOMS_CREATE);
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
        SecurityEvents.passed(Held.TUTOR, null, tutorId, saved.getId());
        return this.mapper.toView(saved);
    }

    private void verifyTutor(final School school, final UUID tutorId) {
        if(! this.adultDirectory.lockIfTeacher(tutorId)) {
            throw new UnresolvableReferenceException("No teacher found with id " + tutorId);
        }
        this.staffCheck.verifyMember(school, tutorId);
    }

    /**
     * Updates a classroom's course and group.
     *
     * @param id      the classroom's id
     * @param command the changes
     *
     * @return the updated classroom, if it exists
     */
    public Optional<ClassroomView> update(final UUID id, final @Valid UpdateClassroomCommand command) {
        AuthenticatedPrincipal.requirePermission(CLASSROOMS_UPDATE);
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
    public boolean delete(final UUID id) {
        AuthenticatedPrincipal.requirePermission(CLASSROOMS_DELETE);
        final Optional<Classroom> found = this.classroomRepository.findForUpdate(id);
        if(found.isEmpty()) {
            return false;
        }
        final Classroom classroom = found.get();
        this.policy.authorizeDelete(classroom);
        classroom.getTeacherIds()
                 .forEach(teacher -> SecurityEvents.removed(Held.CLASSROOM_TEACHER, teacher, id));
        this.classroomRepository.delete(classroom);
        SecurityEvents.passed(Held.TUTOR, classroom.getTutorId(), null, id);
        SecurityEvents.deleted(Deleted.CLASSROOM, id);
        return true;
    }

}
