package edu.lyra.members.api;

import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** What the trust of the AWS account, which is deployed by hand, must agree on with what Terraform then does in it. */
class AwsTrustConsistencyTest extends InfrastructureFixture {

    private static final String TRUST = "infra/aws/trust.yml";

    @Test
    void theAccountTrustsTheWorkspaceTheRootRunsIn() {
        final String trusted = valueIn(TRUST, "Workspace:\\s*Type: String\\s*Default: (\\S+)");
        assertThat(trusted).isEqualTo(valueIn("infra/aws/versions.tf", "workspaces \\{\\s*name = \"([^\"]+)\""));
    }

    @Test
    void terraformManagesTheRolesOfTheApplicationButNotItsOwn() {
        final String managed = valueIn(TRUST, ":role/([^*'\\s]+)\\*'");
        for(final String module : new String[]{"api", "registry"}) {
            final String name = valueIn("infra/aws/modules/" + module + "/variables.tf",
                                        "variable \"name\" \\{[^}]*?default\\s*=\\s*\"([^\"]+)\"");
            assertThat(name).startsWith(managed);
        }
        assertThat(Pattern.compile("RoleName: (\\S+)").matcher(read(TRUST)).results())
                .hasSize(2).noneMatch(role -> role.group(1).startsWith(managed));
    }

    @Test
    void theApplicationTrustsTheTenantTheStackSetsUp() {
        final String domain = valueIn("infra/auth0/deployments.tfdeploy.hcl", "auth0_domain\\s*=\\s*\"([^\"]+)\"");
        assertThat(valueIn("infra/aws/main.tf", "JWT_ISSUER_URI\\s*=\\s*\"([^\"]+)\""))
                .isEqualTo("https://" + domain + "/");
    }

}
