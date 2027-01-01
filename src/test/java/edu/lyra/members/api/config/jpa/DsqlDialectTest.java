package edu.lyra.members.api.config.jpa;

import org.hibernate.engine.jdbc.dialect.spi.DialectResolutionInfo;
import org.hibernate.tool.schema.internal.StandardForeignKeyExporter;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;

class DsqlDialectTest {

    // AWS's dialect adds "not valid", which is for a table with rows: Hibernate only creates tables that have none.
    @Test
    void createsForeignKeysAsHibernateDoes() {
        assertThat(new DsqlDialect(mock(DialectResolutionInfo.class, RETURNS_DEEP_STUBS)).getForeignKeyExporter()).isExactlyInstanceOf(StandardForeignKeyExporter.class);
    }

}
