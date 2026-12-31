package edu.lyra.members.api.school.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.school.domain.Classroom;
import edu.lyra.members.api.school.domain.ClassroomRepository;
import edu.lyra.members.api.school.domain.School;
import edu.lyra.members.api.school.domain.SchoolRepository;
import edu.lyra.members.api.school.domain.StaffMember;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import static edu.lyra.members.api.config.security.Permission.CLASSROOMS_READ;
import static edu.lyra.members.api.config.security.Permission.SCHOOLS_CREATE;
import static edu.lyra.members.api.config.security.Permission.SCHOOLS_DELETE;
import static edu.lyra.members.api.config.security.Permission.SCHOOLS_READ;
import static edu.lyra.members.api.config.security.Permission.SCHOOLS_UPDATE;
import static edu.lyra.members.api.config.security.Permission.TEACHERS_READ;

/**
 * Manages schools and their staff, whatever protocol the request arrived through.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Slf4j
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Validated
@Transactional(readOnly = true)
public class SchoolService {

    private final SchoolRepository      repository;
    private final StaffMemberRepository staffMemberRepository;
    private final ClassroomRepository   classroomRepository;

    private final SchoolMapper mapper;
    private final SchoolPolicy policy;

    /**
     * Finds a school by id.
     *
     * @param id the school's id
     *
     * @return the school, if it exists
     */
    public Optional<SchoolView> findById(final UUID id) {
        AuthenticatedPrincipal.requirePermission(SCHOOLS_READ);
        return this.ownOnly(this.repository.findById(id));
    }

    /**
     * Lists schools.
     *
     * @param pageable the requested page
     *
     * @return the page of schools
     */
    public Page<SchoolView> findAll(final Pageable pageable) {
        AuthenticatedPrincipal.requirePermission(SCHOOLS_READ);
        final Pageable ordered = School.ORDER.of(pageable);
        if(! AuthenticatedPrincipal.isApplication()) {
            return this.repository.findAll(ordered).map(this.mapper::toView);
        }
        return AuthenticatedPrincipal.schoolOfApplication()
                                     .map(own -> this.repository.findPageById(own, ordered))
                                     .orElseGet(() -> Page.empty(ordered))
                                     .map(this.mapper::toView);
    }

    /**
     * Finds the school a teacher works at.
     *
     * @param teacherId the teacher's id
     *
     * @return the school, if the teacher is on any school's staff
     */
    public Optional<SchoolView> findByTeacher(final UUID teacherId) {
        AuthenticatedPrincipal.requirePermission(TEACHERS_READ, SCHOOLS_READ);
        return this.ownOnly(this.staffMemberRepository.findById(teacherId).map(StaffMember::getSchool));
    }

    /**
     * Finds the school a classroom belongs to.
     *
     * @param classroomId the classroom's id
     *
     * @return the school, if the classroom exists
     */
    public Optional<SchoolView> findByClassroom(final UUID classroomId) {
        AuthenticatedPrincipal.requirePermission(CLASSROOMS_READ, SCHOOLS_READ);
        return this.ownOnly(this.classroomRepository.findById(classroomId).map(Classroom::getSchool));
    }

    /**
     * Creates a school.
     *
     * @param command the new school's data
     *
     * @return the created school
     */
    @Transactional
    public SchoolView create(final @Valid SchoolCommand command) {
        AuthenticatedPrincipal.requirePermission(SCHOOLS_CREATE);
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
    public Optional<SchoolView> update(final UUID id, final @Valid SchoolCommand command) {
        AuthenticatedPrincipal.requirePermission(SCHOOLS_UPDATE);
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
        AuthenticatedPrincipal.requirePermission(SCHOOLS_DELETE);
        final Optional<School> found = this.repository.findById(id);
        if(found.isEmpty()) {
            return false;
        }
        final School school = found.get();
        this.policy.authorizeDelete(school);
        this.repository.delete(school);
        return true;
    }

    // To an application, another school is one that does not exist.
    private Optional<SchoolView> ownOnly(final Optional<School> found) {
        return found.filter(school -> AuthenticatedPrincipal.mayRead(school.getId())).map(this.mapper::toView);
    }

}
