package edu.lyra.members.api.adult.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.domain.AdultRepository;
import edu.lyra.members.api.config.jpa.RetryOnConflict;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import static edu.lyra.members.api.config.security.Permission.TEACHERS_CREATE;
import static edu.lyra.members.api.config.security.Permission.TEACHERS_DELETE;
import static edu.lyra.members.api.config.security.Permission.TEACHERS_UPDATE;

/**
 * Changes teachers, whatever protocol the request arrived through.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Slf4j
@Validated
@Transactional
@RetryOnConflict
public class TeacherCommandService {

    private final RoleHolders   teachers;
    private final TeacherPolicy policy;

    TeacherCommandService(
            final AdultRepository adultRepository,
            final AdultMapper mapper,
            final TeacherPolicy policy
    ) {
        this.teachers = new RoleHolders(RoleFlag.TEACHER, adultRepository, mapper);
        this.policy   = policy;
    }

    /**
     * Registers the authenticated caller as a teacher, keeping their identity if they already have an account. Whoever
     * lost the role to an admin cannot take it back like this.
     *
     * @param command the caller's data
     *
     * @return the new teacher
     */
    public AdultView register(final @Valid RegisterAdultCommand command) {
        AuthenticatedPrincipal.requirePermission(TEACHERS_CREATE);
        final AdultView teacher =
                this.teachers.register(command, adult -> this.policy.authorizeRegistration(adult));
        log.debug("Created teacher {}", teacher.id());
        return teacher;
    }

    /**
     * Updates a teacher's identity.
     *
     * @param id      the teacher's id
     * @param command the changes
     *
     * @return the updated teacher, if there is one
     */
    public Optional<AdultView> update(final UUID id, final @Valid UpdateAdultCommand command) {
        AuthenticatedPrincipal.requirePermission(TEACHERS_UPDATE);
        return this.teachers.update(id, command, teacher -> this.policy.authorizeUpdate(teacher));
    }

    /**
     * Removes the teacher role; the account itself is kept. If an admin does it, only an admin gives the role back.
     *
     * @param id the teacher's id
     *
     * @return {@code false} if there is no teacher with that id
     */
    public boolean delete(final UUID id) {
        AuthenticatedPrincipal.requirePermission(TEACHERS_DELETE);
        return this.teachers.delete(id, teacher -> this.policy.authorizeDelete(teacher));
    }

}
