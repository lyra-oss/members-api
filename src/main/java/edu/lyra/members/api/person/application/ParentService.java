package edu.lyra.members.api.person.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.person.domain.Person;
import edu.lyra.members.api.person.domain.PersonRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages parents, whatever protocol the request arrived through.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Slf4j
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Transactional(readOnly = true)
public class ParentService {

    private final PersonRepository personRepository;
    private final KidRepository    kidRepository;
    private final PersonMapper     mapper;
    private final ParentPolicy     policy;

    /**
     * Finds a parent by id.
     *
     * @param id the parent's id
     *
     * @return the parent, if there is one
     */
    public Optional<PersonView> findById(final UUID id) {
        return this.personRepository.findByIdAndParentTrue(id).map(this.mapper::toView);
    }

    /**
     * Lists parents.
     *
     * @param pageable the requested page
     *
     * @return the page of parents
     */
    public Page<PersonView> findAll(final Pageable pageable) {
        return this.personRepository.findParents(pageable).map(this.mapper::toView);
    }

    /**
     * Registers the authenticated caller as a parent, keeping their identity if they already have an account.
     *
     * @param command the caller's data
     *
     * @return the new parent
     */
    @Transactional
    public PersonView register(final RegisterPersonCommand command) {
        final UUID subject = AuthenticatedPrincipal.requireCurrentId();
        final Person person = this.personRepository.findById(subject).orElseGet(() -> {
            final Person newPerson = this.mapper.toEntity(command);
            newPerson.setId(subject);
            return newPerson;
        });
        if(person.isParent()) {
            throw new DuplicateKeyException("Person %s is already registered as a parent".formatted(subject));
        }
        person.setParent(true);
        final Person saved = this.personRepository.save(person);
        log.debug("Created parent {}", saved.getId());
        return this.mapper.toView(saved);
    }

    /**
     * Updates a parent's identity.
     *
     * @param id      the parent's id
     * @param command the changes
     *
     * @return the updated parent, if there is one
     */
    @Transactional
    public Optional<PersonView> update(final UUID id, final UpdatePersonCommand command) {
        return this.personRepository.findByIdAndParentTrue(id).map(parent -> {
            this.policy.authorizeUpdate(parent);
            this.mapper.update(command, parent);
            return this.mapper.toView(this.personRepository.save(parent));
        });
    }

    /**
     * Removes the parent role; the account itself is kept.
     *
     * @param id the parent's id
     *
     * @return {@code false} if there is no parent with that id
     */
    @Transactional
    public boolean delete(final UUID id) {
        final Optional<Person> found = this.personRepository.findByIdAndParentTrue(id);
        if(found.isEmpty()) {
            return false;
        }
        final Person parent = found.get();
        this.policy.authorizeDelete(parent);
        parent.setParent(false);
        this.personRepository.save(parent);
        return true;
    }

    /**
     * Finds a kid's parent.
     *
     * @param kidId the kid's id
     *
     * @return the parent, if the kid exists and has one
     */
    public Optional<PersonView> findByKid(final UUID kidId) {
        return this.kidRepository.findById(kidId).map(Kid::getParentId)
                                 .flatMap(this.personRepository::findByIdAndParentTrue).map(this.mapper::toView);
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
    public boolean bindKid(final UUID parentId, final UUID kidId) {
        final Optional<Person> parent = this.personRepository.findByIdAndParentTrue(parentId);
        final Optional<Kid>    kid    = this.kidRepository.findById(kidId);
        if(parent.isEmpty() || kid.isEmpty()) {
            return false;
        }
        this.policy.authorizeKidBinding(parent.get(), kid.get());
        kid.get().setParentId(parentId);
        this.kidRepository.save(kid.get());
        return true;
    }

}
