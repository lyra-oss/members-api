package edu.lyra.members.api.adult.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.adult.domain.AdultRepository;
import edu.lyra.members.api.adult.exceptions.AlreadyRegisteredException;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.config.security.SecurityEvents;
import lombok.RequiredArgsConstructor;

/**
 * What registering, updating and removing the holder of a role have in common. The service that calls this checks the
 * permission, runs the transaction and asks its policy between reading the account and changing it.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@RequiredArgsConstructor
class RoleHolders {

    private final RoleFlag        role;
    private final AdultRepository repository;
    private final AdultMapper     mapper;

    // The account to give the role to: the caller's own, or a new one if they have none.
    Adult candidate(final RegisterAdultCommand command) {
        final UUID  subject = AuthenticatedPrincipal.requireCurrentId();
        final Adult adult   = this.repository.findById(subject).orElseGet(() -> {
            final Adult newAdult = this.mapper.toEntity(command);
            newAdult.setId(subject);
            return newAdult;
        });
        if(this.role.isHeldBy(adult)) {
            throw new AlreadyRegisteredException(
                    "Adult %s is already registered as a %s".formatted(subject, this.role.label()));
        }
        return adult;
    }

    AdultView give(final Adult adult) {
        this.role.set(adult, true);
        final Adult saved = this.repository.save(adult);
        SecurityEvents.granted(this.role.held(), saved.getId());
        return this.mapper.toView(saved);
    }

    Optional<Adult> find(final UUID id) {
        return this.role.find(this.repository, id);
    }

    AdultView update(final Adult holder, final UpdateAdultCommand command) {
        this.mapper.update(command, holder);
        return this.mapper.toView(this.repository.save(holder));
    }

    // Takes the write lock.
    Optional<Adult> findForRemoval(final UUID id) {
        return this.role.findForUpdate(this.repository, id);
    }

    // The account is kept. If an admin removes the role, only an admin gives it back.
    void remove(final Adult holder) {
        this.role.set(holder, false);
        this.role.setRevoked(holder, AuthenticatedPrincipal.isAdmin());
        this.repository.save(holder);
        SecurityEvents.removed(this.role.held(), holder.getId());
    }

}
