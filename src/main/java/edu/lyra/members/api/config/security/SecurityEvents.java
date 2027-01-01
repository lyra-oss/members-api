package edu.lyra.members.api.config.security;

import java.util.Objects;
import java.util.UUID;

import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Writes the changes that matter for security to the log (OWASP ASVS 5.0, V16.3): who was given or lost a role, and
 * what was deleted. It takes ids and nothing else, so that no personal data gets there.
 *
 * <p>An entry is written once the database keeps the change: a use case may be rolled back, or run again.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Slf4j
@UtilityClass
public class SecurityEvents {

    /** What a person holds that lets them see or change data: the last two are over one school or classroom. */
    public enum Held {
        PARENT, TEACHER, DIRECTOR, TUTOR
    }

    /** What can be deleted, besides a role. */
    public enum Deleted {
        KID, SCHOOL, CLASSROOM
    }

    /**
     * A person was given a role.
     *
     * @param role   what they hold now
     * @param person their id
     */
    public void granted(final Held role, final UUID person) {
        SecurityEvents.role("role-granted", role, person, null);
    }

    /**
     * A person lost a role.
     *
     * @param role   what they held
     * @param person their id
     */
    public void removed(final Held role, final UUID person) {
        SecurityEvents.role("role-removed", role, person, null);
    }

    /**
     * A role over one school or classroom passed from a person to another. Nothing is written if it stays with
     * whoever had it.
     *
     * @param role the role
     * @param from who had it, if anybody
     * @param to   who has it now, if anybody
     * @param over the school's or the classroom's id
     */
    public void passed(
            final Held role,
            final @Nullable UUID from,
            final @Nullable UUID to,
            final UUID over
    ) {
        if(Objects.equals(from, to)) {
            return;
        }
        if(from != null) {
            SecurityEvents.role("role-removed", role, from, over);
        }
        if(to != null) {
            SecurityEvents.role("role-granted", role, to, over);
        }
    }

    /**
     * Something was deleted.
     *
     * @param type what it was
     * @param id   its id
     */
    public void deleted(final Deleted type, final UUID id) {
        final String by = SecurityEvents.caller();
        SecurityEvents.onceCommitted(() -> log.info("Security event: deleted type={} id={} by={}", type, id, by));
    }

    private void role(final String event, final Held role, final UUID person, final @Nullable UUID over) {
        final String by = SecurityEvents.caller();
        SecurityEvents.onceCommitted(() -> log.info("Security event: {} role={} person={} over={} by={}",
                                                    event, role, person, over == null ? "-" : over, by));
    }

    static String caller() {
        return AuthenticatedPrincipal.currentCaller().orElse("-");
    }

    private void onceCommitted(final Runnable write) {
        if(! TransactionSynchronizationManager.isSynchronizationActive()) {
            write.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                write.run();
            }
        });
    }

}
