package edu.lyra.members.api.adult.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.TeacherScope;
import edu.lyra.members.api.config.jpa.RetryOnConflict;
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
@RetryOnConflict
public class TeacherQueryService {

    private final AdultViewRepository   views;
    private final TeacherScope          scope;
    private final TeacherMailVisibility mails;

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
        return this.views.findTeacherById(id).map(this.mails::shown);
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
        final boolean         mail  = this.mails.showsMail();
        final Page<AdultView> found = TeacherMailVisibility.order(mail).page(pageable, ordered ->
                AuthenticatedPrincipal.isApplication() ?
                        this.views.findTeachersByIdIn(this.scope.teachersOfApplication(), ordered) :
                        this.views.findTeachers(ordered));
        return mail ? found : found.map(AdultView::withoutMail);
    }

}
