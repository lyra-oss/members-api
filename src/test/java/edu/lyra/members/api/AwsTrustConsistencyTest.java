package edu.lyra.members.api;

import java.util.Arrays;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** What the trust of the AWS account, which is deployed by hand, must agree on with what Terraform then does in it. */
class AwsTrustConsistencyTest extends InfrastructureFixture {

    private static final String TRUST = "infra/aws/trust.yml";

    @Test
    void anAccountCanTrustTheWorkspaceOfTheRegistryAndOfEachEnvironment() {
        final String allowed = valueIn(TRUST, "AllowedValues: \\[ ([^\\]]+) \\]");
        final String registry = valueIn("infra/aws/registry/versions.tf", "workspaces \\{\\s*name = \"([^\"]+)\"");
        final String environments =
                valueIn("infra/aws/environment/variables.tf", "contains\\(\\[([^]]+)], var\\.environment\\)");

        assertThat(allowed.split(", ")).containsExactlyElementsOf(Stream.concat(
                Stream.of(registry),
                Arrays.stream(environments.split(", ")).map(name -> "members-api-" + name.replace("\"", ""))).toList());
    }

    @Test
    void terraformManagesTheRolesOfTheApplicationButNotItsOwn() {
        final String managed = valueIn(TRUST, ":role/([^*'\\s]+)\\*'");
        for(final String module : new String[]{"platform", "registry", "service"}) {
            final String name = valueIn("infra/aws/modules/" + module + "/variables.tf",
                                        "variable \"name\" \\{[^}]*?default\\s*=\\s*\"([^\"]+)\"");
            assertThat(name).startsWith(managed);
        }
        assertThat(Pattern.compile("RoleName: (\\S+)").matcher(read(TRUST)).results())
                .hasSize(2).noneMatch(role -> role.group(1).startsWith(managed));
    }

    @Test
    void theRoleThatReleasesCannotHandABuildOtherCommands() {
        assertThat(read(TRUST)).containsPattern(
                "Effect: Deny\\s+Action: codebuild:StartBuild\\s+Resource: '\\*'\\s+Condition:\\s+"
                + "'Null': \\{ 'codebuild:source\\.buildspec': 'false' }");
    }

    @Test
    void theApplicationTrustsTheTenantTheStackSetsUp() {
        final String domain = valueIn("infra/auth0/deployments.tfdeploy.hcl", "auth0_domain\\s*=\\s*\"([^\"]+)\"");
        assertThat(valueIn("infra/aws/environment/main.tf", "staging\\s*=\\s*\"([^\"]+)\""))
                .isEqualTo("https://" + domain + "/");
    }

}
