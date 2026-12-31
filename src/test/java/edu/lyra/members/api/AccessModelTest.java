package edu.lyra.members.api;

import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

// Reads infra/auth0/access-model.yaml and security/permissions.json, so it is tagged for the Terraform-only run (see
// InfrastructureFixture).
@Tag("infra")
class AccessModelTest {

    /**
     * The permissions only an administrator may hold. The architecture tests treat an endpoint requiring one of them as
     * admin-only, and the authorization manager relies on it: granting one to another role would open the endpoint to
     * that role. Change this set only on purpose, together with the policies.
     */
    private static final Set<String> ADMIN_ONLY =
            Set.of("adults.read", "adults.update", "schools.create", "schools.update", "schools.delete");

    @Test
    void onlyAdministratorsHoldAdminPermissions() {
        assertEquals(ADMIN_ONLY, AccessModel.load().adminOnly());
    }

    @Test
    void everyPermissionOfARoleExists() {
        final AccessModel model = AccessModel.load();
        model.roles().forEach((role, permissions) ->
                assertThat(model.permissions().keySet()).as("permissions of %s", role).containsAll(permissions));
    }

    @Test
    void aConsumerMayHoldOnlyPermissionsThatExistAndNeverOneOfTheAdministrators() {
        final AccessModel model = AccessModel.load();
        assertThat(model.permissions().keySet()).containsAll(model.consumerPermissions());
        assertThat(model.consumerPermissions()).isNotEmpty().doesNotContainAnyElementsOf(ADMIN_ONLY);
    }

    @Test
    void administratorsHoldEveryPermission() {
        final AccessModel model = AccessModel.load();
        assertThat(model.roles()).containsEntry("admin", model.permissions().keySet());
    }

}
