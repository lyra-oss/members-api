package edu.lyra.members.api.config.jpa;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

class SchemaValidationConfigurationTest {

    @Test
    void checksTheSchemaAndNeverChangesIt() {
        final Flyway flyway = mock(Flyway.class);

        new SchemaValidationConfiguration().validateOnly().migrate(flyway);

        verify(flyway).validate();
        verifyNoMoreInteractions(flyway);
    }

}
