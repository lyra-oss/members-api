package edu.lyra.members.api.config.security;

import java.util.Arrays;

import edu.lyra.members.api.config.web.DeclaredScopes;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PermissionTest {

    @Test
    void thePermissionsAreThoseTheSecuritySchemeDeclares() {
        assertThat(Arrays.stream(Permission.values()).map(Permission::scope))
                .containsExactlyInAnyOrderElementsOf(DeclaredScopes.names());
    }

    @Test
    void anAuthorityIsThePermissionAsAScope() {
        assertThat(Permission.KIDS_READ.authority()).isEqualTo("SCOPE_kids.read");
    }

}
