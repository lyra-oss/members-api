package edu.lyra.members.api.config.cache;

import jakarta.persistence.CacheRetrieveMode;
import jakarta.persistence.CacheStoreMode;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.hibernate.jpa.SpecHints;
import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.ImportRuntimeHints;
import org.springframework.stereotype.Component;
import org.springframework.transaction.TransactionExecution;
import org.springframework.transaction.TransactionExecutionListener;

/**
 * A transaction that may write does not decide on what the cache says: it reads the database, and puts what it reads in
 * the cache. So a check before a write sees what is stored, whatever happened to the cache.
 */
@Component
@ImportRuntimeHints(CacheRuntimeHints.class)
@RequiredArgsConstructor
class WritesReadTheDatabase
        implements TransactionExecutionListener {

    private final EntityManager entityManager;

    @Override
    public void afterBegin(final TransactionExecution transaction, final @Nullable Throwable beginFailure) {
        if(beginFailure == null && ! transaction.isReadOnly()) {
            // As properties: Session.setCacheMode does not reach EntityManager.find, which reads these.
            this.entityManager.setProperty(SpecHints.HINT_SPEC_CACHE_RETRIEVE_MODE, CacheRetrieveMode.BYPASS);
            this.entityManager.setProperty(SpecHints.HINT_SPEC_CACHE_STORE_MODE, CacheStoreMode.REFRESH);
        }
    }

}
