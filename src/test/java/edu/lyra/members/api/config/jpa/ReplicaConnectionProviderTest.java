package edu.lyra.members.api.config.jpa;

import com.zaxxer.hikari.HikariDataSource;
import org.hibernate.engine.jdbc.connections.spi.ConnectionProvider;
import org.hibernate.service.UnknownUnwrapTypeException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** What Hibernate asks a provider besides its connections. */
class ReplicaConnectionProviderTest {

    private final ConnectionProvider connections =
            new ReplicaConnectionProvider(new HikariDataSource(), new HikariDataSource(), () -> false);

    @Test
    void keepsItsConnectionsForTheTransaction() {
        assertThat(this.connections.supportsAggressiveRelease()).isFalse();
    }

    @Test
    void passesForNothingElse() {
        assertThat(this.connections.isUnwrappableAs(HikariDataSource.class)).isFalse();
        assertThatThrownBy(() -> this.connections.unwrap(HikariDataSource.class))
                .isInstanceOf(UnknownUnwrapTypeException.class);
    }

}
