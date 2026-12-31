package edu.lyra.members.api.school.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.school.domain.Classroom;
import edu.lyra.members.api.school.domain.ClassroomRepository;
import edu.lyra.members.api.school.domain.SchoolRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

import static edu.lyra.members.api.config.security.Permission.CLASSROOMS_READ;
import static edu.lyra.members.api.config.security.Permission.SCHOOLS_READ;

/**
 * Reads classrooms, whatever protocol the request arrived through.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Transactional(readOnly = true)
public class ClassroomQueryService {

    private final ClassroomRepository classroomRepository;
    private final SchoolRepository    schoolRepository;
    private final ClassroomMapper     mapper;

    /**
     * Finds a classroom by id.
     *
     * @param id the classroom's id
     *
     * @return the classroom, if it exists
     */
    public Optional<ClassroomView> findById(final UUID id) {
        AuthenticatedPrincipal.requirePermission(CLASSROOMS_READ);
        return this.classroomRepository.findById(id)
                                       .filter(classroom -> AuthenticatedPrincipal.mayRead(
                                               classroom.getSchool().getId()))
                                       .map(this.mapper::toView);
    }

    /**
     * Lists classrooms.
     *
     * @param pageable the requested page
     *
     * @return the page of classrooms
     */
    public Page<ClassroomView> findAll(final Pageable pageable) {
        AuthenticatedPrincipal.requirePermission(CLASSROOMS_READ);
        final Pageable ordered = Classroom.ORDER.of(pageable);
        if(! AuthenticatedPrincipal.isApplication()) {
            return this.classroomRepository.findAll(ordered).map(this.mapper::toView);
        }
        return AuthenticatedPrincipal.schoolOfApplication()
                                     .map(own -> this.classroomRepository.findBySchoolId(own, ordered))
                                     .orElseGet(() -> Page.empty(ordered))
                                     .map(this.mapper::toView);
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
        AuthenticatedPrincipal.requirePermission(SCHOOLS_READ, CLASSROOMS_READ);
        if(! AuthenticatedPrincipal.mayRead(schoolId) || ! this.schoolRepository.existsById(schoolId)) {
            return Optional.empty();
        }
        return Optional.of(this.classroomRepository.findBySchoolId(schoolId, Classroom.ORDER.of(pageable))
                                                   .map(this.mapper::toView));
    }

}
