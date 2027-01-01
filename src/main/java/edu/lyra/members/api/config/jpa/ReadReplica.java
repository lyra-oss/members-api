package edu.lyra.members.api.config.jpa;

import java.util.Map;

import com.zaxxer.hikari.HikariDataSource;
import lombok.RequiredArgsConstructor;
import org.hibernate.cfg.JdbcSettings;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.transaction.TransactionExecution;
import org.springframework.transaction.TransactionExecutionListener;

/**
 * Sends what a read-only transaction asks, which is every query of CQRS and no command, to the read replica that
 * {@code members.database.reader-url} names, and the rest to the database itself. A replica lags, so a query may not
 * yet show what a command just wrote.
 *
 * <p>A read-only transaction takes its connection as it begins, between the two calls of the listener, which is when
 * Hibernate asks {@link ReplicaConnectionProvider} for it.
 *
 * <p>It does so without the cache: what a query read from a replica that lags would stay in it, as if it were current,
 * until it expired. As {@link IamDatabaseLoginPostProcessor}, it decides as it starts, and not with a bean condition.
 */
@Component
@RequiredArgsConstructor
class ReadReplica
        implements HibernatePropertiesCustomizer, TransactionExecutionListener, DisposableBean {

    /** The property that names the replica. */
    static final String READER_URL = "members.database.reader-url";

    private final Environment                      environment;
    private final ObjectProvider<HikariDataSource> database;
    private final ThreadLocal<Boolean>             beginsReadOnly = ThreadLocal.withInitial(() -> false);

    private @Nullable HikariDataSource replica;

    @Override
    public void customize(final Map<String, Object> hibernate) {
        final String url = this.environment.getProperty(READER_URL, "");
        if(url.isEmpty()) {
            return;
        }
        if(Boolean.TRUE.equals(this.environment.getProperty("members.cache.enabled", Boolean.class))) {
            throw new IllegalStateException(
                    "%s excludes members.cache.enabled: the cache would keep what a replica that lags says, as current"
                            .formatted(READER_URL));
        }
        final HikariDataSource writer = this.database.getObject();
        final HikariDataSource reader = this.replicaOf(writer, url);
        this.replica = reader;
        hibernate.put(JdbcSettings.CONNECTION_PROVIDER,
                      new ReplicaConnectionProvider(writer, reader, this.beginsReadOnly::get));
    }

    @Override
    public void beforeBegin(final TransactionExecution transaction) {
        this.beginsReadOnly.set(transaction.isReadOnly());
    }

    @Override
    public void afterBegin(final TransactionExecution transaction, final @Nullable Throwable beginFailure) {
        this.beginsReadOnly.remove();
    }

    /** A pool set up as the writer's, which connects at its first use: a replica that is down stops no command. */
    HikariDataSource replicaOf(final HikariDataSource writer, final String url) {
        final HikariDataSource reader = new HikariDataSource();
        writer.copyStateTo(reader);
        reader.setJdbcUrl(url);
        reader.setReadOnly(true);
        reader.setPoolName("reader");
        // An IAM token is signed for one host: the replica needs its own.
        IamDatabaseLoginPostProcessor.logInWithIam(reader, this.environment);
        return reader;
    }

    @Override
    public void destroy() {
        if(this.replica != null) {
            this.replica.close();
        }
    }

}
