package edu.lyra.members.api.school.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.config.jpa.RetryOnConflict;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.school.domain.Classroom;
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
@RetryOnConflict
public class ClassroomQueryService {

    private final ClassroomViewRepository views;
    private final SchoolViewRepository    schools;

    /**
     * Finds a classroom by id.
     *
     * @param id the classroom's id
     *
     * @return the classroom, if it exists
     */
    public Optional<ClassroomView> findById(final UUID id) {
        AuthenticatedPrincipal.requirePermission(CLASSROOMS_READ);
        if(! AuthenticatedPrincipal.isApplication()) {
            return this.views.findViewById(id);
        }
        return AuthenticatedPrincipal.schoolOfApplication()
                                     .flatMap(own -> this.views.findViewByIdAndSchoolId(id, own));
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
        return Classroom.ORDER.page(pageable, ordered -> {
            if(! AuthenticatedPrincipal.isApplication()) {
                return this.views.findViewsBy(ordered);
            }
            return AuthenticatedPrincipal.schoolOfApplication()
                                         .map(own -> this.views.findViewsBySchoolId(own, ordered))
                                         .orElseGet(() -> Page.empty(ordered));
        });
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
        if(! AuthenticatedPrincipal.mayRead(schoolId) || ! this.schools.existsById(schoolId)) {
            return Optional.empty();
        }
        return Optional.of(Classroom.ORDER.page(pageable,
                                                 ordered -> this.views.findViewsBySchoolId(schoolId, ordered)));
    }

}
