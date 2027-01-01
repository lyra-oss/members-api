package edu.lyra.members.api.config.security;

import java.util.UUID;

import edu.lyra.members.api.config.security.SecurityEvents.Deleted;
import edu.lyra.members.api.config.security.SecurityEvents.Held;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityEventsTest {

    private static final UUID PERSON = UUID.randomUUID();
    private static final UUID OTHER  = UUID.randomUUID();
    private static final UUID SCHOOL = UUID.randomUUID();

    @RegisterExtension
    final RecordedLog log = RecordedLog.ofSecurityEvents();

    @AfterEach
    void forget() {
        SecurityContextHolder.clearContext();
        if(TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void anEntryNamesWhatChangedAndWhoDidIt() {
        final UUID admin = UUID.randomUUID();
        TestAuthentication.authenticateAs(admin);

        SecurityEvents.granted(Held.PARENT, PERSON);
        SecurityEvents.removed(Held.TEACHER, PERSON);
        SecurityEvents.deleted(Deleted.KID, OTHER);

        assertThat(this.log.messages()).containsExactly(
                "Security event: role-granted role=PARENT person=%s over=- by=%s".formatted(PERSON, admin),
                "Security event: role-removed role=TEACHER person=%s over=- by=%s".formatted(PERSON, admin),
                "Security event: deleted type=KID id=%s by=%s".formatted(OTHER, admin));
    }

    @Test
    void aRoleThatPassesIsRemovedFromOneAndGrantedToTheOther() {
        SecurityEvents.passed(Held.DIRECTOR, PERSON, OTHER, SCHOOL);

        assertThat(this.log.messages()).containsExactly(
                "Security event: role-removed role=DIRECTOR person=%s over=%s by=-".formatted(PERSON, SCHOOL),
                "Security event: role-granted role=DIRECTOR person=%s over=%s by=-".formatted(OTHER, SCHOOL));
    }

    @Test
    void aRoleFromOrToNobodyIsOneEntry() {
        SecurityEvents.passed(Held.TUTOR, null, PERSON, SCHOOL);
        SecurityEvents.passed(Held.TUTOR, PERSON, null, SCHOOL);

        assertThat(this.log.messages()).containsExactly(
                "Security event: role-granted role=TUTOR person=%s over=%s by=-".formatted(PERSON, SCHOOL),
                "Security event: role-removed role=TUTOR person=%s over=%s by=-".formatted(PERSON, SCHOOL));
    }

    @Test
    void aRoleThatStaysIsNoChange() {
        SecurityEvents.passed(Held.TUTOR, PERSON, PERSON, SCHOOL);
        SecurityEvents.passed(Held.TUTOR, null, null, SCHOOL);

        assertThat(this.log.messages()).isEmpty();
    }

    @Test
    void anEntryIsWrittenOnlyOnceTheChangeIsCommitted() {
        TransactionSynchronizationManager.initSynchronization();

        SecurityEvents.deleted(Deleted.SCHOOL, SCHOOL);

        assertThat(this.log.messages()).isEmpty();
        TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
        assertThat(this.log.messages()).hasSize(1);
    }

}
