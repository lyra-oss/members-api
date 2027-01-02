package edu.lyra.members.api.kid.application;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.AdultDirectory;
import edu.lyra.members.api.config.jpa.RetryOnConflict;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.config.security.SecurityEvents;
import edu.lyra.members.api.config.security.SecurityEvents.Deleted;
import edu.lyra.members.api.config.security.SecurityEvents.Held;
import edu.lyra.members.api.exceptions.UnresolvableReferenceException;
import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.kid.exceptions.BirthdateNotInThePastException;
import edu.lyra.members.api.school.ClassroomDirectory;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import static edu.lyra.members.api.config.security.Permission.KIDS_CREATE;
import static edu.lyra.members.api.config.security.Permission.KIDS_DELETE;
import static edu.lyra.members.api.config.security.Permission.KIDS_UPDATE;

/**
 * Changes kids, whatever protocol the request arrived through.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Slf4j
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Validated
@Transactional
@RetryOnConflict
public class KidCommandService {

    private final KidRepository      kidRepository;
    private final AdultDirectory     adultDirectory;
    private final ClassroomDirectory classroomDirectory;
    private final KidMapper          mapper;
    private final KidPolicy          policy;

    /**
     * Registers a kid under the authenticated parent.
     *
     * @param command the kid's data
     *
     * @return the registered kid
     */
    public KidView create(final @Valid CreateKidCommand command) {
        AuthenticatedPrincipal.requirePermission(KIDS_CREATE);
        requirePast(command.birthdate());
        final Kid  kid     = this.mapper.toEntity(command);
        final UUID subject = AuthenticatedPrincipal.requireCurrentId();
        this.policy.authorizeCreate(subject);
        kid.setParentId(subject);
        final Kid saved = this.kidRepository.save(kid);
        log.debug("Created kid {} under parent {}", saved.getId(), subject);
        SecurityEvents.granted(Held.PARENT, subject, saved.getId());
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
    public Optional<KidView> update(final UUID id, final @Valid UpdateKidCommand command) {
        AuthenticatedPrincipal.requirePermission(KIDS_UPDATE);
        return this.kidRepository.findById(id).map(kid -> {
            this.policy.authorizeUpdate(kid, command);
            Optional.ofNullable(command.birthdate()).ifPresent(KidCommandService::requirePast);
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
            SecurityEvents.passed(Held.PARENT, kid.getParentId(), parentId, kid.getId());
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
    public boolean delete(final UUID id) {
        AuthenticatedPrincipal.requirePermission(KIDS_DELETE);
        final Optional<Kid> found = this.kidRepository.findById(id);
        if(found.isEmpty()) {
            return false;
        }
        final Kid kid = found.get();
        this.policy.authorizeDelete(kid);
        this.kidRepository.delete(kid);
        SecurityEvents.removed(Held.PARENT, kid.getParentId(), id);
        SecurityEvents.deleted(Deleted.KID, id);
        return true;
    }

}
