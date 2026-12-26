package edu.lyra.members.api;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The token of HCP Terraform that can change what runs, and the settings of the repository, is a secret of environments
 * that take main alone, and so is the key of the app that merges. As a secret of the repository, a workflow of any
 * branch could use it.
 */
class DeployTokenConsistencyTest
        extends InfrastructureFixture {

    @ParameterizedTest
    @ValueSource(strings = { "secrets.TF_DEPLOY_TOKEN", "secrets.MERGE_APP_PRIVATE_KEY" })
    void everyJobWithTheSecretRunsInAnEnvironmentThatTakesMainAlone(final String secret) {
        final Map<String, String> jobs = new TreeMap<>();
        Workflow.all().forEach(workflow -> jobs.putAll(workflow.environmentsOfTheJobsWith(secret)));

        assertThat(jobs).isNotEmpty().allSatisfy((job, environment) -> assertThat(named(environment))
                .as(job).isNotEmpty().allSatisfy(this::takesMainAlone));
    }

    // Set for a whole workflow, it would reach the jobs that have no environment.
    @ParameterizedTest
    @ValueSource(strings = { "secrets.TF_DEPLOY_TOKEN", "secrets.MERGE_APP_PRIVATE_KEY" })
    void noWorkflowGivesTheSecretToAllItsJobs(final String secret) {
        assertThat(Workflow.all()).noneMatch(workflow -> workflow.common().toString().contains(secret));
    }

    private void takesMainAlone(final String environment) {
        assertThat(read("infra/github/modules/repository/environments.tf"))
                .containsPattern("\\b" + environment + "\\s*= \\{ branches = \\[\"main\"]");
    }

    // The names behind what a job says: a deployment runs in the environment that it is asked for.
    private static List<String> named(final String environment) {
        assertThat(environment).isNotEmpty();
        return environment.equals("${{ inputs.environment }}")
               ? List.of(valueIn(".github/workflows/deploy.yml", "options: \\[ ([^\\]]+) \\]").split(", "))
               : List.of(environment);
    }

}
