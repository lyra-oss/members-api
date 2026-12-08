package edu.lyra.members.api.kid.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.exceptions.UnresolvableReferenceException;
import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.person.PersonDirectory;
import edu.lyra.members.api.school.ClassroomDirectory;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages kids, whatever protocol the request arrived through.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Slf4j
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Transactional(readOnly = true)
public class KidService {

    private final KidRepository                 kidRepository;
    private final PersonDirectory               personDirectory;
    private final ClassroomDirectory            classroomDirectory;
    private final KidMapper                     mapper;
    private final KidPolicy                     policy;

    /**
     * Finds a kid by id.
     *
     * @param id the kid's id
     *
     * @return the kid, if they exist
     */
    public Optional<KidView> findById(final UUID id) {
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
        return this.findOwnOrAll(pageable).map(this.mapper::toView);
    }

    private Page<Kid> findOwnOrAll(final Pageable pageable) {
        if(AuthenticatedPrincipal.isAdmin()) {
            return this.kidRepository.findAll(pageable);
        }
        return AuthenticatedPrincipal.currentId()
                .filter(_ -> AuthenticatedPrincipal.hasRole("parent"))
                .map(parentId -> this.kidRepository.findByParentIdOrderByNameAsc(parentId, pageable))
                .orElseGet(() -> Page.empty(pageable));
    }

    /**
     * Lists a parent's kids.
     *
     * @param parentId the parent's id
     * @param pageable the requested page
     *
     * @return the page of kids, or empty if there is no such parent
     */
    public Optional<Page<KidView>> findByParent(final UUID parentId, final Pageable pageable) {
        if(! this.personDirectory.isParent(parentId)) {
            return Optional.empty();
        }
        this.policy.authorizeParentListing(parentId);
        return Optional.of(
                this.kidRepository.findByParentIdOrderByNameAsc(parentId, pageable).map(this.mapper::toView));
    }

    /**
     * Registers a kid under the authenticated parent.
     *
     * @param command the kid's data
     *
     * @return the registered kid
     */
    @Transactional
    public KidView create(final CreateKidCommand command) {
        final Kid  kid     = this.mapper.toEntity(command);
        final UUID subject = AuthenticatedPrincipal.requireCurrentId();
        this.policy.authorizeCreate(subject);
        kid.setParentId(subject);
        final Kid saved = this.kidRepository.save(kid);
        log.debug("Created kid {} under parent {}", saved.getId(), subject);
        return this.mapper.toView(saved);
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
    public Optional<KidView> update(final UUID id, final UpdateKidCommand command) {
        return this.kidRepository.findById(id).map(kid -> {
            final UUID newParentId    = this.resolveParent(command.parent(), kid.getParentId());
            final UUID newClassroomId = this.resolveClassroom(command.classroom(), kid.getClassroomId());
            this.policy.authorizeUpdate(kid, newParentId, newClassroomId);
            this.mapper.update(command, kid);
            kid.setParentId(newParentId);
            kid.setClassroomId(newClassroomId);
            return this.mapper.toView(this.kidRepository.save(kid));
        });
    }

    private UUID resolveParent(final UUID requested, final UUID current) {
        if(requested == null) {
            return current;
        }
        if(! this.personDirectory.lockIfParent(requested)) {
            throw new UnresolvableReferenceException("No parent found with id " + requested);
        }
        return requested;
    }

    private UUID resolveClassroom(final UUID requested, final UUID current) {
        if(requested == null) {
            return current;
        }
        if(! this.classroomDirectory.lockIfExists(requested)) {
            throw new UnresolvableReferenceException("No classroom found with id " + requested);
        }
        return requested;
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
        final Optional<Kid> found = this.kidRepository.findById(id);
        if(found.isEmpty()) {
            return false;
        }
        final Kid kid = found.get();
        this.policy.authorizeDelete(kid);
        this.kidRepository.delete(kid);
        return true;
    }

    /**
     * Links an existing kid to a parent.
     *
     * @param parentId the parent's id
     * @param kidId    the kid's id
     *
     * @return {@code false} if there is no such parent or kid
     */
    @Transactional
    public boolean bindParent(final UUID parentId, final UUID kidId) {
        final Optional<Kid> kid = this.kidRepository.findById(kidId);
        if(kid.isEmpty() || ! this.personDirectory.lockIfParent(parentId)) {
            return false;
        }
        this.policy.authorizeBinding(kid.get(), parentId);
        kid.get().setParentId(parentId);
        this.kidRepository.save(kid.get());
        return true;
    }

    /**
     * Enrols a kid in a classroom.
     *
     * @param classroomId the classroom's id
     * @param kidId       the kid's id
     *
     * @return {@code false} if there is no such classroom or kid
     */
    @Transactional
    public boolean enroll(final UUID classroomId, final UUID kidId) {
        final Optional<Kid> kid = this.kidRepository.findById(kidId);
        if(kid.isEmpty() || ! this.classroomDirectory.lockIfExists(classroomId)) {
            return false;
        }
        this.policy.authorizeRosterChange(classroomId);
        kid.get().setClassroomId(classroomId);
        this.kidRepository.save(kid.get());
        return true;
    }

    /**
     * Takes a kid out of a classroom.
     *
     * @param classroomId the classroom's id
     * @param kidId       the kid's id
     *
     * @return {@code false} if the kid is not enrolled in that classroom
     */
    @Transactional
    public boolean unenroll(final UUID classroomId, final UUID kidId) {
        final Optional<Kid> found = this.kidRepository.findById(kidId)
                .filter(kid -> classroomId.equals(kid.getClassroomId()));
        if(found.isEmpty()) {
            return false;
        }
        this.policy.authorizeRosterChange(classroomId);
        found.get().setClassroomId(null);
        this.kidRepository.save(found.get());
        return true;
    }

    /**
     * Lists the kids of one of a school's classrooms.
     *
     * @param schoolId    the school's id
     * @param classroomId the classroom's id
     * @param pageable    the requested page
     *
     * @return the page of kids, or empty if the school has no such classroom
     */
    public Optional<Page<KidView>> findByClassroom(
            final UUID schoolId,
            final UUID classroomId,
            final Pageable pageable
    ) {
        if(! this.classroomDirectory.belongsTo(classroomId, schoolId)) {
            return Optional.empty();
        }
        this.policy.authorizeClassroomListing(classroomId);
        return Optional.of(this.kidRepository.findByClassroomIdOrderByNameAsc(classroomId, pageable)
                                             .map(this.mapper::toView));
    }

}
