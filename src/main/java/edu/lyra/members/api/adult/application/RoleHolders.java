package edu.lyra.members.api.adult.application;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.adult.domain.AdultRepository;
import edu.lyra.members.api.adult.exceptions.AlreadyRegisteredException;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.config.security.SecurityEvents;
import lombok.RequiredArgsConstructor;

/**
 * What registering, updating and removing the holder of a role have in common. The service that calls this checks the
 * permission, runs the transaction and says which of its policy's checks authorizes the change.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@RequiredArgsConstructor
class RoleHolders {

    private final RoleFlag        role;
    private final AdultRepository repository;
    private final AdultMapper     mapper;

    // Gives the role to the caller, creating their account if they have none.
    AdultView register(final RegisterAdultCommand command, final Consumer<Adult> authorize) {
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
        authorize.accept(adult);
        this.role.set(adult, true);
        final Adult saved = this.repository.save(adult);
        SecurityEvents.granted(this.role.held(), saved.getId());
        return this.mapper.toView(saved);
    }

    Optional<AdultView> update(
            final UUID id,
            final UpdateAdultCommand command,
            final Consumer<Adult> authorize
    ) {
        return this.role.find(this.repository, id).map(holder -> {
            authorize.accept(holder);
            this.mapper.update(command, holder);
            return this.mapper.toView(this.repository.save(holder));
        });
    }

    // The account is kept. If an admin removes the role, only an admin gives it back.
    boolean delete(final UUID id, final Consumer<Adult> authorize) {
        final Optional<Adult> found = this.role.findForUpdate(this.repository, id);
        if(found.isEmpty()) {
            return false;
        }
        final Adult holder = found.get();
        authorize.accept(holder);
        this.role.set(holder, false);
        this.role.setRevoked(holder, AuthenticatedPrincipal.isAdmin());
        this.repository.save(holder);
        SecurityEvents.removed(this.role.held(), id);
        return true;
    }

}
