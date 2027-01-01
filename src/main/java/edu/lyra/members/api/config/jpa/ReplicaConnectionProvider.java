package edu.lyra.members.api.config.jpa;

import java.io.Serial;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.function.BooleanSupplier;

import com.zaxxer.hikari.HikariDataSource;
import lombok.RequiredArgsConstructor;
import org.hibernate.engine.jdbc.connections.spi.ConnectionProvider;
import org.hibernate.service.UnknownUnwrapTypeException;

/** Gives Hibernate its connections: the replica's while a read-only transaction begins, else the database's. */
@RequiredArgsConstructor
class ReplicaConnectionProvider
        implements ConnectionProvider {

    @Serial
    private static final long serialVersionUID = 1L;

    private final transient HikariDataSource writer;
    private final transient HikariDataSource replica;
    private final transient BooleanSupplier  beginsReadOnly;

    @Override
    public Connection getConnection()
            throws SQLException {
        return (this.beginsReadOnly.getAsBoolean() ? this.replica : this.writer).getConnection();
    }

    @Override
    public void closeConnection(final Connection connection)
            throws SQLException {
        connection.close();
    }

    @Override
    public boolean supportsAggressiveRelease() {
        return false;
    }

    @Override
    public boolean isUnwrappableAs(final Class<?> type) {
        return false;
    }

    @Override
    public <T> T unwrap(final Class<T> type) {
        throw new UnknownUnwrapTypeException(type);
    }

}
