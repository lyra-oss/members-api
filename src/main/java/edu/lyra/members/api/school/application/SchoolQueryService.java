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
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

import static edu.lyra.members.api.config.security.Permission.CLASSROOMS_READ;
import static edu.lyra.members.api.config.security.Permission.SCHOOLS_READ;
import static edu.lyra.members.api.config.security.Permission.TEACHERS_READ;

/**
 * Reads schools, whatever protocol the request arrived through.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Transactional(readOnly = true)
public class SchoolQueryService {

    private final SchoolRepository      repository;
    private final StaffMemberRepository staffMemberRepository;
    private final ClassroomRepository   classroomRepository;
    private final SchoolMapper          mapper;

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

    // To an application, another school is one that does not exist.
    private Optional<SchoolView> ownOnly(final Optional<School> found) {
        return found.filter(school -> AuthenticatedPrincipal.mayRead(school.getId())).map(this.mapper::toView);
    }

}
