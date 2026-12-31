package edu.lyra.members.api.adult.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.TeacherScope;
import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.adult.domain.AdultRepository;
import edu.lyra.members.api.adult.exceptions.AlreadyRegisteredException;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import static edu.lyra.members.api.config.security.Permission.TEACHERS_CREATE;
import static edu.lyra.members.api.config.security.Permission.TEACHERS_DELETE;
import static edu.lyra.members.api.config.security.Permission.TEACHERS_READ;
import static edu.lyra.members.api.config.security.Permission.TEACHERS_UPDATE;

/**
 * Manages teachers, whatever protocol the request arrived through.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Slf4j
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Validated
@Transactional(readOnly = true)
public class TeacherService {

    private final AdultRepository adultRepository;
    private final AdultMapper     mapper;
    private final TeacherPolicy   policy;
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

    /**
     * Registers the authenticated caller as a teacher, keeping their identity if they already have an account. Whoever
     * lost the role to an admin cannot take it back like this.
     *
     * @param command the caller's data
     *
     * @return the new teacher
     */
    @Transactional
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
    @Transactional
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
    @Transactional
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
        return true;
    }

}
