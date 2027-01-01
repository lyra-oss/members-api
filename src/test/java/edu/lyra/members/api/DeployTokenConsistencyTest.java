package edu.lyra.members.api;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.FieldSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The token of HCP Terraform that can change what runs, and the settings of the repository, is a secret of environments
 * that take main alone, and so are the keys of the apps. As a secret of the repository, a workflow of any branch could
 * use it.
 */
class DeployTokenConsistencyTest
        extends InfrastructureFixture {

    private static final String       RELEASE_KEY    = "secrets.RELEASE_APP_PRIVATE_KEY";
    private static final String       RETIREMENT_KEY = "secrets.RETIREMENT_APP_PRIVATE_KEY";
    private static final List<String> SECRETS        =
            List.of("secrets.TF_DEPLOY_TOKEN", "secrets.MERGE_APP_PRIVATE_KEY", RELEASE_KEY, RETIREMENT_KEY);

    @ParameterizedTest
    @FieldSource("SECRETS")
    void everyJobWithTheSecretRunsInAnEnvironmentThatTakesMainAlone(final String secret) {
        assertThat(jobsWith(secret)).isNotEmpty().allSatisfy(
                (job, environment) -> hasTheRules(job, environment, "branches = \\[\"main\"],"));
    }

    // Set for a whole workflow, it would reach the jobs that have no environment.
    @ParameterizedTest
    @FieldSource("SECRETS")
    void noWorkflowGivesTheSecretToAllItsJobs(final String secret) {
        assertThat(Workflow.all()).noneMatch(workflow -> workflow.common().toString().contains(secret));
    }

    // Its environment refuses the release branches, so a job that names the key there would fail in a release.
    @Test
    void theKeyOfTheReleasesIsForTheWorkflowThatOpensTheirPullRequestsAlone() {
        assertThat(jobsWith(RELEASE_KEY)).containsOnlyKeys("open-pull-request.yml: open");
    }

    // What it deletes cannot be made again.
    @Test
    void theKeyThatRetiresAVersionWaitsForAnApproval() {
        assertThat(jobsWith(RETIREMENT_KEY)).isNotEmpty().allSatisfy(
                (job, environment) -> hasTheRules(job, environment, "branches = \\[\"main\"], approval = true }"));
    }

    // GitHub makes one that does not exist, open to every branch.
    @Test
    void everyEnvironmentOfAJobIsOneThatTerraformMakes() {
        final Map<String, String> jobs = jobsWith("");
        jobs.values().removeIf(String::isEmpty);

        assertThat(jobs).isNotEmpty().allSatisfy((job, environment) -> hasTheRules(job, environment, "branches = "));
    }

    private static Map<String, String> jobsWith(final String text) {
        final Map<String, String> jobs = new TreeMap<>();
        Workflow.all().forEach(workflow -> jobs.putAll(workflow.environmentsOfTheJobsWith(text)));
        return jobs;
    }

    private static void hasTheRules(final String job, final String environment, final String rules) {
        assertThat(named(environment)).as(job).isNotEmpty().allSatisfy(
                name -> assertThat(read("infra/github/modules/repository/environments.tf"))
                        .containsPattern("\\b" + name + "\\s*= \\{ " + rules));
    }

    // The names behind what a job says: a deployment runs in the environment that it is asked for.
    private static List<String> named(final String environment) {
        assertThat(environment).isNotEmpty();
        return environment.equals("${{ inputs.environment }}")
               ? List.of(valueIn(".github/workflows/deploy.yml", "options: \\[ ([^\\]]+) \\]").split(", "))
               : List.of(environment);
    }

}
