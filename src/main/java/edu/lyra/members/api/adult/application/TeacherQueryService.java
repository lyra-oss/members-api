package edu.lyra.members.api.adult.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.TeacherScope;
import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.adult.domain.AdultRepository;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

import static edu.lyra.members.api.config.security.Permission.TEACHERS_READ;

/**
 * Reads teachers, whatever protocol the request arrived through.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Transactional(readOnly = true)
public class TeacherQueryService {

    private final AdultRepository adultRepository;
    private final AdultMapper     mapper;
    private final TeacherScope    scope;

    /**
     * Finds a teacher by id.
     *
     * @param id the teacher's id
     *
     * @return the teacher, if there is one
     */
    public Optional<AdultView> findById(final UUID id) {
        AuthenticatedPrincipal.requirePermission(TEACHERS_READ);
        if(AuthenticatedPrincipal.isApplication() && ! this.scope.teachersOfApplication().contains(id)) {
            return Optional.empty();
        }
        return this.adultRepository.findByIdAndTeacherTrue(id).map(this.mapper::toView);
    }

    /**
     * Lists teachers.
     *
     * @param pageable the requested page
     *
     * @return the page of teachers
     */
    public Page<AdultView> findAll(final Pageable pageable) {
        AuthenticatedPrincipal.requirePermission(TEACHERS_READ);
        final Pageable ordered = Adult.ORDER.of(pageable);
        final Page<Adult> teachers = AuthenticatedPrincipal.isApplication() ?
                this.adultRepository.findByTeacherTrueAndIdIn(this.scope.teachersOfApplication(), ordered) :
                this.adultRepository.findByTeacherTrue(ordered);
        return teachers.map(this.mapper::toView);
    }

}
