package edu.lyra.members.api.config.jpa;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

import com.zaxxer.hikari.HikariDataSource;
import org.hibernate.cfg.JdbcSettings;
import org.hibernate.engine.jdbc.connections.spi.ConnectionProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.transaction.TransactionExecution;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ReadReplicaTest {

    private static final String READER = "jdbc:h2:mem:replica-of-the-unit";

    private final MockEnvironment     environment = new MockEnvironment();
    private final HikariDataSource    writer      = new HikariDataSource();
    private final Map<String, Object> hibernate   = new HashMap<>();
    private final ReadReplica         replica;

    ReadReplicaTest() {
        this.writer.setJdbcUrl("jdbc:h2:mem:writer-of-the-unit");
        this.writer.setUsername("members_api");
        this.writer.setMaximumPoolSize(2);
        final ObjectProvider<HikariDataSource> database = mock();
        when(database.getObject()).thenReturn(this.writer);
        this.replica = new ReadReplica(this.environment, database);
    }

    @AfterEach
    void close() {
        this.replica.destroy();
        this.writer.close();
    }

    @Test
    void leavesHibernateAsItIsWithoutAReplica() {
        this.environment.setProperty(ReadReplica.READER_URL, "");

        this.replica.customize(this.hibernate);

        assertThat(this.hibernate).isEmpty();
    }

    @Test
    void refusesAReplicaTogetherWithTheCache() {
        this.environment.setProperty(ReadReplica.READER_URL, READER);
        this.environment.setProperty("members.cache.enabled", "true");

        assertThatThrownBy(() -> this.replica.customize(this.hibernate))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("members.cache.enabled");
    }

    @Test
    void givesTheReplicasConnectionsOnlyWhileAReadOnlyTransactionBegins() throws SQLException {
        final ConnectionProvider connections = this.connections();
        final TransactionExecution query = mock();
        when(query.isReadOnly()).thenReturn(true);

        assertThat(urlOf(connections)).contains("writer-of-the-unit");

        this.replica.beforeBegin(query);
        assertThat(urlOf(connections)).contains("replica-of-the-unit");

        this.replica.afterBegin(query, null);
        assertThat(urlOf(connections)).contains("writer-of-the-unit");

        this.replica.beforeBegin(mock(TransactionExecution.class));
        assertThat(urlOf(connections)).contains("writer-of-the-unit");
    }

    @Test
    void closesTheReplicasPoolWithTheApplication() throws SQLException {
        final ConnectionProvider connections = this.connections();
        final TransactionExecution query = mock();
        when(query.isReadOnly()).thenReturn(true);
        this.replica.beforeBegin(query);
        urlOf(connections);

        this.replica.destroy();

        assertThatThrownBy(connections::getConnection).isInstanceOf(SQLException.class);
    }

    @Test
    void setsUpTheReplicasPoolAsTheWritersWithALoginOfItsOwn() {
        this.environment.setProperty("AWS_REGION", "eu-west-1");
        IamDatabaseLoginPostProcessor.logInWithIam(this.writer, this.environment);

        try(HikariDataSource reader = this.replica.replicaOf(this.writer, READER)) {
            assertThat(reader.getJdbcUrl()).isEqualTo(READER);
            assertThat(reader.getUsername()).isEqualTo("members_api");
            assertThat(reader.getMaximumPoolSize()).isEqualTo(2);
            assertThat(reader.isReadOnly()).isTrue();
            assertThat(reader.getPoolName()).isEqualTo("reader");
            assertThat(reader.getCredentialsProvider()).isInstanceOf(IamDatabaseLogin.class)
                                                       .isNotSameAs(this.writer.getCredentialsProvider());
        }
    }

    private ConnectionProvider connections() {
        this.environment.setProperty(ReadReplica.READER_URL, READER);
        this.replica.customize(this.hibernate);
        return (ConnectionProvider) this.hibernate.get(JdbcSettings.CONNECTION_PROVIDER);
    }

    private static String urlOf(final ConnectionProvider connections) throws SQLException {
        final Connection connection = connections.getConnection();
        final String url = connection.getMetaData().getURL();
        connections.closeConnection(connection);
        assertThat(connection.isClosed()).isTrue();
        return url;
    }

}
