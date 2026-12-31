package edu.lyra.members.api.config.cache;

import jakarta.persistence.CacheRetrieveMode;
import jakarta.persistence.CacheStoreMode;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.TransactionExecution;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class WritesReadTheDatabaseTest {

    private final EntityManager         entityManager = mock(EntityManager.class);
    private final TransactionExecution  transaction   = mock(TransactionExecution.class);
    private final WritesReadTheDatabase listener      = new WritesReadTheDatabase(this.entityManager);

    @Test
    void readsTheDatabaseInATransactionThatMayWrite() {
        this.listener.afterBegin(this.transaction, null);

        verify(this.entityManager).setProperty("jakarta.persistence.cache.retrieveMode", CacheRetrieveMode.BYPASS);
        verify(this.entityManager).setProperty("jakarta.persistence.cache.storeMode", CacheStoreMode.REFRESH);
    }

    @Test
    void leavesAReadOnlyTransactionToTheCache() {
        when(this.transaction.isReadOnly()).thenReturn(true);

        this.listener.afterBegin(this.transaction, null);

        verifyNoInteractions(this.entityManager);
    }

    @Test
    void hasNothingToSetWhenNoTransactionBegan() {
        this.listener.afterBegin(this.transaction, new IllegalStateException("no connection"));

        verifyNoInteractions(this.entityManager);
    }

}
