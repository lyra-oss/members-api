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

    /** The environments that hold it: a job names one, or takes the one of a deployment. */
    private static final List<String> HOLDERS = List.of("infrastructure", "staging", "production");

    @Test
    void onlyAJobOfAnEnvironmentThatHoldsItUsesTheToken() {
        final Map<String, String> environments = new TreeMap<>();
        Workflow.all().forEach(workflow -> environments.putAll(workflow.environmentsOfTheJobsWith(TOKEN)));

        assertThat(environments).isNotEmpty().allSatisfy(
                (job, environment) -> assertThat(environment).as(job)
                                                             .isIn("infrastructure", "${{ inputs.environment }}"));
    }

    // Set for a whole workflow, it would reach the jobs that have no environment.
    @Test
    void noWorkflowGivesTheTokenToAllItsJobs() {
        assertThat(Workflow.all()).noneMatch(workflow -> workflow.common().toString().contains(TOKEN));
    }

    @Test
    void thoseEnvironmentsTakeMainAlone() {
        final String environments = read("infra/github/modules/repository/environments.tf");
        for(final String name : HOLDERS) {
            assertThat(environments).containsPattern(name + "\\s*= \\{ branches = \\[\"main\"]");
        }
    }

}
