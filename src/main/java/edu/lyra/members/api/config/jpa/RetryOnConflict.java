package edu.lyra.members.api.config.jpa;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.resilience.annotation.Retryable;

/**
 * Runs a use case again when the database refuses it because of what another transaction did at the same time. Aurora
 * DSQL takes no locks that make one wait: it lets both run and refuses the second to commit (SQLSTATE 40001), which it
 * does to a read too, after a change to the schema. A stale version of a row
 * ({@link OptimisticLockingFailureException}) is not retried: the caller has to read what changed. Every use case
 * carries it, and only the outermost transaction runs again ({@code OutermostTransaction}).
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Retryable(includes = ConcurrencyFailureException.class, excludes = OptimisticLockingFailureException.class,
           predicate = OutermostTransaction.class, maxRetries = 3, delay = 20, jitter = 10, multiplier = 2)
public @interface RetryOnConflict {}
