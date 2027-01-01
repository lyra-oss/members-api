package edu.lyra.members.api.config.jpa;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static org.assertj.core.api.Assertions.assertThat;

class OutermostTransactionTest {

    private final OutermostTransaction predicate = new OutermostTransaction();

    @AfterEach
    void endTheTransaction() {
        TransactionSynchronizationManager.setActualTransactionActive(false);
    }

    @Test
    void retriesWhatRanInATransactionOfItsOwn() throws NoSuchMethodException {
        assertThat(this.retries()).isTrue();
    }

    @Test
    void leavesTheRetryToTheCallerThatHasATransaction() throws NoSuchMethodException {
        TransactionSynchronizationManager.setActualTransactionActive(true);

        assertThat(this.retries()).isFalse();
    }

    private boolean retries() throws NoSuchMethodException {
        return this.predicate.shouldRetry(Object.class.getMethod("hashCode"), new CannotAcquireLockException("40001"));
    }

}
