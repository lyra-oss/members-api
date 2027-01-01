package edu.lyra.members.api.config.jpa;

import jakarta.persistence.Timeout;
import org.hibernate.dialect.Dialect;
import org.hibernate.engine.jdbc.dialect.spi.DialectResolutionInfo;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DsqlDialectResolverTest {

    private final DsqlDialectResolver resolver = new DsqlDialectResolver();

    @Test
    void givesPostgresqlAndDsqlTheDialectWithTheLighterReadLock() {
        final Dialect dialect = this.resolver.resolveDialect(database("PostgreSQL"));

        assertThat(dialect).isInstanceOf(DsqlDialect.class);
        assertThat(dialect.getReadLockString(Timeout.seconds(1))).isEqualTo(" for key share");
        assertThat(dialect.getReadLockString(-1)).isEqualTo(" for key share");
    }

    @Test
    void createsIndexesAsPostgresqlDoes() {
        final Dialect dialect = this.resolver.resolveDialect(database("PostgreSQL"));

        assertThat(dialect.getCreateIndexString(false)).isEqualTo("create index");
        assertThat(dialect.getCreateIndexString(true)).isEqualTo("create unique index");
    }

    @Test
    void leavesAnyOtherDatabaseToHibernate() {
        assertThat(this.resolver.resolveDialect(database("H2"))).isNull();
    }

    private static DialectResolutionInfo database(final String name) {
        final DialectResolutionInfo info = mock(RETURNS_DEEP_STUBS);
        when(info.getDatabaseName()).thenReturn(name);
        return info;
    }

}
