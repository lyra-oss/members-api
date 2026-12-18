package edu.lyra.members.api;

import edu.lyra.members.api.environment.Auth0Tenant;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** What the application, the tests and Terraform must agree on about the Auth0 tenant. */
class AuthorizationServerConsistencyTest extends InfrastructureFixture {

    @Test
    void theApiAcceptsTheAudienceTheTenantIssuesAndTheTestsRequest() {
        final String accepted = valueIn("src/main/resources/application.properties", "jwt\\.audiences=(\\S+)");
        final String issued   = valueIn("infra/auth0/modules/tenant/variables.tf",
                                        "variable \"api_identifier\" \\{[^}]*?default\\s*=\\s*\"([^\"]+)\"");
        assertThat(accepted).isEqualTo(issued).isEqualTo(Auth0Tenant.AUDIENCE);
    }

    @Test
    void theTestsExpectTheIssuerOfTheTenantTheStackSetsUp() {
        final String domain = valueIn("infra/auth0/deployments.tfdeploy.hcl", "auth0_domain\\s*=\\s*\"([^\"]+)\"");
        assertThat("https://" + domain + "/").isEqualTo(Auth0Tenant.ISSUER);
    }

    @Test
    void theTestUsersLookUpTheConnectionTheTenantCreates() {
        final String created = valueIn("infra/auth0/modules/tenant/login.tf",
                                       "resource \"auth0_connection\" \"users\" \\{\\s*name\\s*=\\s*\"([^\"]+)\"");
        final String looked  = valueIn("infra/auth0/modules/test-users/variables.tf",
                                       "variable \"connection_name\" \\{[^}]*?default\\s*=\\s*\"([^\"]+)\"");
        assertThat(looked).isEqualTo(created);
    }

}
