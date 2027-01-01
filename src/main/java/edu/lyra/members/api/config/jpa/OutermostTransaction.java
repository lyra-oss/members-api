package edu.lyra.members.api.config.jpa;

import java.lang.reflect.Method;

import org.springframework.resilience.retry.MethodRetryPredicate;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Lets a use case run again only if it ran in a transaction of its own. Inside the transaction of a caller, what failed
 * is the caller's work, and the caller is the one to run again.
 */
class OutermostTransaction
        implements MethodRetryPredicate {

    @Override
    public boolean shouldRetry(final Method method, final Throwable failure) {
        return ! TransactionSynchronizationManager.isActualTransactionActive();
    }

}
