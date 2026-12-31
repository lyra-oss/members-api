package edu.lyra.members.api.config.security;

import java.util.Arrays;
import java.util.UUID;

import org.junit.jupiter.api.function.Executable;
import org.springframework.security.access.AccessDeniedException;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateHolding;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Checks that a use case refuses whoever lacks one of the permissions it takes. */
public final class PermissionRefusals {

    private PermissionRefusals() {}

    public static void assertRefusedWithoutAnyOf(final Executable useCase, final Permission... required) {
        assertThat(required).isNotEmpty();
        for(final Permission missing : required) {
            authenticateHolding(UUID.randomUUID(), Arrays.stream(Permission.values())
                    .filter(permission -> permission != missing).toArray(Permission[]::new));
            assertThat(assertThrows(AccessDeniedException.class, useCase))
                    .hasMessageContaining(missing.scope());
        }
    }

}
