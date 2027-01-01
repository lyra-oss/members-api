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
    void anAccountCanBeThatOfTheRegistryOrOfEachEnvironment() {
        final String allowed = valueIn(TRUST, "AllowedValues: \\[ ([^\\]]+) \\]");
        final String environments = valueIn("infra/aws/modules/environment/variables.tf",
                                            "contains\\(\\[([^]]+)], var\\.environment\\)");

        assertThat(allowed.split(", ")).containsExactlyElementsOf(Stream.concat(
                Stream.of("registry"),
                Arrays.stream(environments.split(", ")).map(name -> name.replace("\"", ""))).toList());
    }

    @Test
    void itTrustsTheWorkspaceAndTheStackByTheirNames() {
        final String registry = valueIn("infra/aws/registry/versions.tf", "workspaces \\{\\s*name = \"([^\"]+)\"");
        assertThat(read(TRUST)).contains(":workspace:" + registry + ":run_phase:plan")
                               .contains(":workspace:" + registry + ":run_phase:apply")
                               .contains(":stack:${Stack}:deployment:${Account}:operation:*");
        assertThat(valueIn(TRUST, "Stack:\\s+Type: String\\s+Default: (\\S+)"))
                .isEqualTo(valueIn("scripts/aws-stack.sh", "(?m)^stack=(\\S+)$"));
        assertThat(read("infra/aws/providers.tfcomponent.hcl")).contains(":role/hcp-terraform\"");
        assertThat(read(TRUST)).contains("RoleName: hcp-terraform\n");
    }

    @Test
    void theRoleOfADeploymentOnlyLooksUnlessItIsAnApply() {
        final String role = valueIn(TRUST, "(?s)\\n  Deployment:\\n(.+)\\nOutputs:");
        final long allowed = Pattern.compile("Effect: Allow\\s+(Not)?Action: (?!sts:)").matcher(role).results().count();

        assertThat(role).contains("ManagedPolicyArns: [ 'arn:aws:iam::aws:policy/ReadOnlyAccess' ]\n");
        assertThat(allowed).isEqualTo(Pattern.compile("'app\\.terraform\\.io:sub': '\\*:operation:apply'")
                                             .matcher(role).results().count()).isPositive();
    }

    @Test
    void aDeploymentNamesTheIdentitiesThatItMayChange() {
        final String role = valueIn(TRUST, "(?s)\\n  Deployment:\\n(.+)\\nOutputs:");

        // " Action: " leaves out "NotAction", which names what a statement does not allow.
        assertThat(role.split("- Effect: "))
                .noneMatch(statement -> statement.contains(" Action: ") && statement.contains("iam:")
                                        && statement.contains("Resource: '*'"));
        assertThat(role).contains(":role/aws-service-role/*'");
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
                .hasSize(3).noneMatch(role -> role.group(1).startsWith(managed));
    }

    @Test
    void noRoleThatReleasesCanHandABuildOtherCommands() {
        assertThat(Pattern.compile("Effect: Deny\\s+Action: codebuild:StartBuild\\s+Resource: '\\*'\\s+Condition:\\s+"
                                   + "'Null': \\{ 'codebuild:source\\.buildspec': 'false' }")
                          .matcher(read(TRUST)).results()).hasSize(2);
    }

    @Test
    void theApplicationTrustsTheTenantTheStackSetsUp() {
        final String domain = valueIn("infra/auth0/deployments.tfdeploy.hcl", "auth0_domain\\s*=\\s*\"([^\"]+)\"");
        assertThat(valueIn("infra/aws/modules/environment/main.tf", "staging\\s*=\\s*\"([^\"]+)\""))
                .isEqualTo("https://" + domain + "/");
    }

}
