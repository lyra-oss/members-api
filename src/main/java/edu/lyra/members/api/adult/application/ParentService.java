package edu.lyra.members.api.adult.application;

import java.util.Optional;
import java.util.UUID;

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

import static edu.lyra.members.api.config.security.Permission.ADULTS_READ;
import static edu.lyra.members.api.config.security.Permission.PARENTS_CREATE;
import static edu.lyra.members.api.config.security.Permission.PARENTS_DELETE;
import static edu.lyra.members.api.config.security.Permission.PARENTS_READ;
import static edu.lyra.members.api.config.security.Permission.PARENTS_UPDATE;

/**
 * Manages parents, whatever protocol the request arrived through.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Slf4j
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Validated
@Transactional(readOnly = true)
public class ParentService {

    private final AdultRepository adultRepository;
    private final AdultMapper     mapper;
    private final ParentPolicy    policy;

    /**
     * Finds a parent by id.
     *
     * @param id the parent's id
     *
     * @return the parent, if there is one
     */
    public Optional<AdultView> findById(final UUID id) {
        AuthenticatedPrincipal.requirePermission(PARENTS_READ);
        return this.adultRepository.findByIdAndParentTrue(id).map(parent -> {
            this.policy.authorizeRead(parent);
            return this.mapper.toView(parent);
        });
    }

    /**
     * Lists parents.
     *
     * @param pageable the requested page
     *
     * @return the page of parents
     */
    public Page<AdultView> findAll(final Pageable pageable) {
        AuthenticatedPrincipal.requirePermission(PARENTS_READ, ADULTS_READ);
        this.policy.authorizeListing();
        return this.adultRepository.findByParentTrue(Adult.ORDER.of(pageable)).map(this.mapper::toView);
    }

    /**
     * Registers the authenticated caller as a parent, keeping their identity if they already have an account. Whoever
     * lost the role to an admin cannot take it back like this.
     *
     * @param command the caller's data
     *
     * @return the new parent
     */
    @Transactional
    public AdultView register(final @Valid RegisterAdultCommand command) {
        AuthenticatedPrincipal.requirePermission(PARENTS_CREATE);
        final UUID   subject = AuthenticatedPrincipal.requireCurrentId();
        final Adult adult  = this.adultRepository.findById(subject).orElseGet(() -> {
            final Adult newAdult = this.mapper.toEntity(command);
            newAdult.setId(subject);
            return newAdult;
        });
        if(adult.isParent()) {
            throw new AlreadyRegisteredException("Adult %s is already registered as a parent".formatted(subject));
        }
        this.policy.authorizeRegistration(adult);
        adult.setParent(true);
        final Adult saved = this.adultRepository.save(adult);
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
    public Optional<AdultView> update(final UUID id, final @Valid UpdateAdultCommand command) {
        AuthenticatedPrincipal.requirePermission(PARENTS_UPDATE);
        return this.adultRepository.findByIdAndParentTrue(id).map(parent -> {
            this.policy.authorizeUpdate(parent);
            this.mapper.update(command, parent);
            return this.mapper.toView(this.adultRepository.save(parent));
        });
    }

    /**
     * Removes the parent role; the account itself is kept. If an admin does it, only an admin gives the role back.
     *
     * @param id the parent's id
     *
     * @return {@code false} if there is no parent with that id
     */
    @Transactional
    public boolean delete(final UUID id) {
        AuthenticatedPrincipal.requirePermission(PARENTS_DELETE);
        final Optional<Adult> found = this.adultRepository.findParentForUpdate(id);
        if(found.isEmpty()) {
            return false;
        }
        final Adult parent = found.get();
        this.policy.authorizeDelete(parent);
        parent.setParent(false);
        parent.setParentRevoked(AuthenticatedPrincipal.isAdmin());
        this.adultRepository.save(parent);
        return true;
    }

}
