package edu.lyra.members.api.kid.application;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.AdultDirectory;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.exceptions.UnresolvableReferenceException;
import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.kid.exceptions.BirthdateNotInThePastException;
import edu.lyra.members.api.school.ClassroomDirectory;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import static edu.lyra.members.api.config.security.Permission.KIDS_CREATE;
import static edu.lyra.members.api.config.security.Permission.KIDS_DELETE;
import static edu.lyra.members.api.config.security.Permission.KIDS_READ;
import static edu.lyra.members.api.config.security.Permission.KIDS_UPDATE;

/**
 * Manages kids, whatever protocol the request arrived through.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Slf4j
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Validated
@Transactional(readOnly = true)
public class KidService {

    private final KidRepository      kidRepository;
    private final AdultDirectory     adultDirectory;
    private final ClassroomDirectory classroomDirectory;

    private final KidMapper mapper;
    private final KidPolicy policy;

    /**
     * Finds a kid by id.
     *
     * @param id the kid's id
     *
     * @return the kid, if they exist
     */
    public Optional<KidView> findById(final UUID id) {
        AuthenticatedPrincipal.requirePermission(KIDS_READ);
        return this.kidRepository.findById(id).map(kid -> {
            this.policy.authorizeRead(kid);
            return this.mapper.toView(kid);
        });
    }

    /**
     * Lists the caller's own kids, or every kid for an admin.
     *
     * @param pageable the requested page
     *
     * @return the page of kids
     */
    public Page<KidView> findAll(final Pageable pageable) {
        AuthenticatedPrincipal.requirePermission(KIDS_READ);
        return this.findOwnOrAll(pageable).map(this.mapper::toView);
    }

    private Page<Kid> findOwnOrAll(final Pageable pageable) {
        final Pageable ordered = Kid.ORDER.of(pageable);
        if(AuthenticatedPrincipal.isAdmin()) {
            return this.kidRepository.findAll(ordered);
        }
        return AuthenticatedPrincipal.currentId()
                .map(parentId -> this.kidRepository.findByParentId(parentId, ordered))
                .orElseGet(() -> Page.empty(pageable));
    }

    /**
     * Registers a kid under the authenticated parent.
     *
     * @param command the kid's data
     *
     * @return the registered kid
     */
    @Transactional
    public KidView create(final @Valid CreateKidCommand command) {
        AuthenticatedPrincipal.requirePermission(KIDS_CREATE);
        requirePast(command.birthdate());
        final Kid  kid     = this.mapper.toEntity(command);
        final UUID subject = AuthenticatedPrincipal.requireCurrentId();
        this.policy.authorizeCreate(subject);
        kid.setParentId(subject);
        final Kid saved = this.kidRepository.save(kid);
        log.debug("Created kid {} under parent {}", saved.getId(), subject);
        return this.mapper.toView(saved);
    }

    private static void requirePast(final LocalDate birthdate) {
        if(! birthdate.isBefore(LocalDate.now(ZoneOffset.UTC))) {
            throw new BirthdateNotInThePastException(birthdate);
        }
    }

    /**
     * Updates a kid, possibly moving them to another parent or classroom.
     *
     * @param id      the kid's id
     * @param command the changes
     *
     * @return the updated kid, if they exist
     */
    @Transactional
    public Optional<KidView> update(final UUID id, final @Valid UpdateKidCommand command) {
        AuthenticatedPrincipal.requirePermission(KIDS_UPDATE);
        return this.kidRepository.findById(id).map(kid -> {
            this.policy.authorizeUpdate(kid, command);
            Optional.ofNullable(command.birthdate()).ifPresent(KidService::requirePast);
            this.relink(command, kid);
            this.mapper.update(command, kid);
            return this.mapper.toView(this.kidRepository.save(kid));
        });
    }

    private void relink(final UpdateKidCommand command, final Kid kid) {
        final UUID parentId = command.parent();
        if(parentId != null) {
            if(! this.adultDirectory.lockIfParent(parentId)) {
                throw new UnresolvableReferenceException("No parent found with id " + parentId);
            }
            kid.setParentId(parentId);
        }
        final UUID classroomId = command.classroom();
        if(classroomId != null) {
            if(! this.classroomDirectory.lockIfExists(classroomId)) {
                throw new UnresolvableReferenceException("No classroom found with id " + classroomId);
            }
            kid.setClassroomId(classroomId);
        }
    }

    /**
     * Deletes a kid.
     *
     * @param id the kid's id
     *
     * @return {@code false} if there is no such kid
     */
    @Transactional
    public boolean delete(final UUID id) {
        AuthenticatedPrincipal.requirePermission(KIDS_DELETE);
        final Optional<Kid> found = this.kidRepository.findById(id);
        if(found.isEmpty()) {
            return false;
        }
        final Kid kid = found.get();
        this.policy.authorizeDelete(kid);
        this.kidRepository.delete(kid);
        return true;
    }

}
