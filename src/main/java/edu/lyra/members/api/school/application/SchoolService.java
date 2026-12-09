package edu.lyra.members.api.school.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.school.domain.Classroom;
import edu.lyra.members.api.school.domain.ClassroomRepository;
import edu.lyra.members.api.school.domain.School;
import edu.lyra.members.api.school.domain.SchoolRepository;
import edu.lyra.members.api.school.domain.StaffMember;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages schools and their staff, whatever protocol the request arrived through.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Slf4j
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Transactional(readOnly = true)
public class SchoolService {

    private final SchoolRepository      repository;
    private final StaffMemberRepository staffMemberRepository;
    private final ClassroomRepository   classroomRepository;
    private final SchoolMapper          mapper;
    private final SchoolPolicy          policy;

    /**
     * Finds a school by id.
     *
     * @param id the school's id
     *
     * @return the school, if it exists
     */
    public Optional<SchoolView> findById(final UUID id) {
        return this.repository.findById(id).map(this.mapper::toView);
    }

    /**
     * Lists schools.
     *
     * @param pageable the requested page
     *
     * @return the page of schools
     */
    public Page<SchoolView> findAll(final Pageable pageable) {
        return this.repository.findAll(pageable).map(this.mapper::toView);
    }

    /**
     * Finds the school a teacher works at.
     *
     * @param teacherId the teacher's id
     *
     * @return the school, if the teacher is on any school's staff
     */
    public Optional<SchoolView> findByTeacher(final UUID teacherId) {
        return this.staffMemberRepository.findById(teacherId).map(StaffMember::getSchool).map(this.mapper::toView);
    }

    /**
     * Finds the school a classroom belongs to.
     *
     * @param classroomId the classroom's id
     *
     * @return the school, if the classroom exists
     */
    public Optional<SchoolView> findByClassroom(final UUID classroomId) {
        return this.classroomRepository.findById(classroomId).map(Classroom::getSchool).map(this.mapper::toView);
    }

    /**
     * Creates a school.
     *
     * @param command the new school's data
     *
     * @return the created school
     */
    @Transactional
    public SchoolView create(final SchoolCommand command) {
        this.policy.authorizeCreate();
        final School saved = this.repository.save(this.mapper.toEntity(command));
        log.debug("Created school {}", saved.getId());
        return this.mapper.toView(saved);
    }

    /**
     * Updates a school.
     *
     * @param id      the school's id
     * @param command the changes
     *
     * @return the updated school, if it exists
     */
    @Transactional
    public Optional<SchoolView> update(final UUID id, final SchoolCommand command) {
        return this.repository.findById(id).map(school -> {
            this.policy.authorizeUpdate(school);
            this.mapper.update(command, school);
            return this.mapper.toView(this.repository.save(school));
        });
    }

    /**
     * Deletes a school that has neither classrooms nor staff.
     *
     * @param id the school's id
     *
     * @return {@code false} if there is no such school
     */
    @Transactional
    public boolean delete(final UUID id) {
        final Optional<School> found = this.repository.findById(id);
        if(found.isEmpty()) {
            return false;
        }
        final School school = found.get();
        this.policy.authorizeDelete(school);
        this.repository.delete(school);
        return true;
    }

}
