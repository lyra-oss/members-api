package edu.lyra.members.api;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The token of HCP Terraform that can change what runs, and the settings of the repository, is a secret of environments
 * that take main alone. As a secret of the repository, a workflow of any branch could use it.
 */
class DeployTokenConsistencyTest
        extends InfrastructureFixture {

    private static final String TOKEN = "secrets.TF_DEPLOY_TOKEN";

    @Test
    void everyJobWithTheTokenRunsInAnEnvironmentThatTakesMainAlone() {
        final Map<String, String> jobs = new TreeMap<>();
        Workflow.all().forEach(workflow -> jobs.putAll(workflow.environmentsOfTheJobsWith(TOKEN)));

        assertThat(jobs).isNotEmpty().allSatisfy((job, environment) -> assertThat(named(environment))
                .as(job).isNotEmpty().allSatisfy(this::takesMainAlone));
    }

    // Set for a whole workflow, it would reach the jobs that have no environment.
    @Test
    void noWorkflowGivesTheTokenToAllItsJobs() {
        assertThat(Workflow.all()).noneMatch(workflow -> workflow.common().toString().contains(TOKEN));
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
