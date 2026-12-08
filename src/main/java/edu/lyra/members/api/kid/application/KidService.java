package edu.lyra.members.api.kid.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.classroom.domain.Classroom;
import edu.lyra.members.api.classroom.domain.ClassroomRepository;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.exceptions.UnresolvableReferenceException;
import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.person.domain.PersonRepository;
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
    private final PersonRepository              personRepository;
    private final ClassroomRepository           classroomRepository;
    private final KidVisibilityStrategyResolver visibilityResolver;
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
        return this.kidRepository.findById(id).map(this.mapper::toView);
    }

    /**
     * Lists the kids the caller may see.
     *
     * @param pageable the requested page
     *
     * @return the page of kids
     */
    public Page<KidView> findAll(final Pageable pageable) {
        return this.visibilityResolver.resolve(pageable).map(this.mapper::toView);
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
        if(! this.personRepository.existsByIdAndParentTrue(parentId)) {
            return Optional.empty();
        }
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
            final UUID      newParentId  = this.resolveParent(command.parent(), kid.getParentId());
            final Classroom newClassroom = this.resolveClassroom(command.classroom(), kid.getClassroom());
            this.policy.authorizeUpdate(kid, newParentId, newClassroom);
            this.mapper.update(command, kid);
            kid.setParentId(newParentId);
            kid.setClassroom(newClassroom);
            return this.mapper.toView(this.kidRepository.save(kid));
        });
    }

    private UUID resolveParent(final UUID requested, final UUID current) {
        if(requested == null) {
            return current;
        }
        if(! this.personRepository.existsByIdAndParentTrue(requested)) {
            throw new UnresolvableReferenceException("No parent found with id " + requested);
        }
        return requested;
    }

    private Classroom resolveClassroom(final UUID requested, final Classroom current) {
        if(requested == null) {
            return current;
        }
        return this.classroomRepository.findById(requested).orElseThrow(
                () -> new UnresolvableReferenceException("No classroom found with id " + requested));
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

}
