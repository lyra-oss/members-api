package edu.lyra.members.api;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** What the release, the deployment workflow, the AWS trust and the GitHub environments must agree on. */
class DeploymentConsistencyTest extends InfrastructureFixture {

    private static final String DEPLOY = ".github/workflows/deploy.yml";

    @Test
    void aReleaseStartsTheDeploymentOfMainWithInputsThatItTakes() {
        final String command = valueIn(".github/workflows/ci.yml", "gh workflow run deploy.yml --ref main (.+)");

        assertThat(command).contains("-f only-newer=true");
        for(final String input : new String[]{"version", "environment", "only-newer"}) {
            assertThat(command).contains("-f " + input + "=");
            assertThat(read(DEPLOY)).contains("\n      " + input + ":\n");
        }
    }

    @Test
    void theJobsThatLogInToAwsRunAsItTrustsThem() {
        // A job with an environment shows AWS the environment in place of the branch.
        for(final String workflow : new String[]{"deploy-image.yml\n  image:", "retire-aws.yml\n  images:"}) {
            final String[] fileAndJob = workflow.split("\n");
            final String   content    = read(".github/workflows/" + fileAndJob[0]);
            assertThat(content.substring(content.indexOf("\n" + fileAndJob[1] + "\n")))
                    .doesNotContain("\n    environment:");
        }
        assertThat(read(DEPLOY)).contains("github.ref == 'refs/heads/main'")
                                .contains("\n    environment: ${{ inputs.environment }}");
        assertThat(read("infra/aws/modules/registry/push.tf")).contains("members-api:ref:refs/heads/main");
    }

    @Test
    void theDeploymentExpectsTheSignatureOfTheWorkflowThatAttestsTheImage() {
        final String action = ".github/actions/copy-release-image/action.yml";
        final String signer = valueIn(action, "--signer-workflow \"\\$GITHUB_REPOSITORY/(\\S+)\"");

        assertThat(read(signer)).contains("subject-digest: ${{ steps.promote.outputs.digest }}");
        assertThat(read(action)).contains("--source-ref \"refs/tags/v$VERSION\" --source-digest \"$COMMIT\"");
    }

    @Test
    void aRetirementReachesEveryEnvironmentToDeployToAndWaitsItsTurn() {
        final String[] environments = valueIn(DEPLOY, "options: \\[ ([^\\]]+) \\]").split(", ");

        assertThat(read(".github/workflows/retire.yml")).contains("'" + String.join(" ", environments) + "'");
        assertThat(read(".github/workflows/retire-aws.yml"))
                .contains("[\"" + String.join("\",\"", environments) + "\"]")
                .contains("group: 'deploy-${{ matrix.environment }}'");
    }

    @Test
    void everyEnvironmentToDeployToTakesTheWorkflowOfMain() {
        final String environments = read("infra/github/modules/repository/environments.tf");
        for(final String name : valueIn(DEPLOY, "options: \\[ ([^\\]]+) \\]").split(", ")) {
            assertThat(environments).containsPattern(name + "\\s*= \\{ branches = \\[\"main\"]");
        }
    }

}
