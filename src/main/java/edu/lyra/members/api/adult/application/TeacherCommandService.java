package edu.lyra.members.api.adult.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.adult.domain.AdultRepository;
import edu.lyra.members.api.adult.exceptions.AlreadyRegisteredException;
import edu.lyra.members.api.config.jpa.RetryOnConflict;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.config.security.SecurityEvents;
import edu.lyra.members.api.config.security.SecurityEvents.Held;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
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
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Validated
@Transactional
@RetryOnConflict
public class TeacherCommandService {

    private final AdultRepository adultRepository;
    private final AdultMapper     mapper;
    private final TeacherPolicy   policy;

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
        final UUID   subject = AuthenticatedPrincipal.requireCurrentId();
        final Adult adult  = this.adultRepository.findById(subject).orElseGet(() -> {
            final Adult newAdult = this.mapper.toEntity(command);
            newAdult.setId(subject);
            return newAdult;
        });
        if(adult.isTeacher()) {
            throw new AlreadyRegisteredException("Adult %s is already registered as a teacher".formatted(subject));
        }
        this.policy.authorizeRegistration(adult);
        adult.setTeacher(true);
        final Adult saved = this.adultRepository.save(adult);
        log.debug("Created teacher {}", saved.getId());
        SecurityEvents.granted(Held.TEACHER, saved.getId());
        return this.mapper.toView(saved);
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
        return this.adultRepository.findByIdAndTeacherTrue(id).map(teacher -> {
            this.policy.authorizeUpdate(teacher);
            this.mapper.update(command, teacher);
            return this.mapper.toView(this.adultRepository.save(teacher));
        });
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
        final Optional<Adult> found = this.adultRepository.findTeacherForUpdate(id);
        if(found.isEmpty()) {
            return false;
        }
        final Adult teacher = found.get();
        this.policy.authorizeDelete(teacher);
        teacher.setTeacher(false);
        teacher.setTeacherRevoked(AuthenticatedPrincipal.isAdmin());
        this.adultRepository.save(teacher);
        SecurityEvents.removed(Held.TEACHER, id);
        return true;
    }

}
