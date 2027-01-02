package edu.lyra.members.api;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.map;

/**
 * The token of HCP Terraform that can change what runs, and the settings of the repository, is a secret of environments
 * that take main alone, and so is the key of the app that merges. As a secret of the repository, a workflow of any
 * branch could use it.
 */
class DeployTokenConsistencyTest
        extends InfrastructureFixture {

    @ParameterizedTest
    @ValueSource(strings = { "TF_DEPLOY_TOKEN", "MERGE_APP_PRIVATE_KEY" })
    void everyJobWithTheSecretRunsInAnEnvironmentThatTakesMainAlone(final String secret) {
        final Map<String, String> jobs = new TreeMap<>();
        Workflow.all().forEach(workflow -> jobs.putAll(workflow.environmentsOfTheJobsWith("secrets." + secret)));
        // The test below holds the callers of the deploy token. No job may pass on the key of the app.
        if("TF_DEPLOY_TOKEN".equals(secret)) {
            jobs.keySet().removeAll(callers(secret).keySet());
        }

        assertThat(jobs).isNotEmpty().allSatisfy((job, environment) -> assertThat(named(environment))
                .as(job).isNotEmpty().allSatisfy(this::takesMainAlone));
    }

    // A job that calls a workflow can have no environment. It names the secret so that it reaches the job of the called
    // workflow whose environment holds it: on main alone, under the same name, and for nothing else.
    @Test
    void aCallerPassesTheDeployTokenOnByItsNameAndOnMainAlone() {
        assertThat(callers("TF_DEPLOY_TOKEN")).isNotEmpty().allSatisfy((name, job) -> {
            assertThat(job.get("if").toString()).as(name).contains("github.ref == 'refs/heads/main'")
                                                .doesNotContain("||");
            assertThat(job.get("secrets")).as(name).asInstanceOf(map(String.class, String.class))
                                          .containsEntry("TF_DEPLOY_TOKEN", "${{ secrets.TF_DEPLOY_TOKEN }}")
                                          .values().filteredOn(value -> value.contains("TF_DEPLOY_TOKEN"))
                                          .hasSize(1);
            assertThat(String.valueOf(job.get("with"))).as(name).doesNotContain("TF_DEPLOY_TOKEN");
        });
    }

    // It would give the called workflow every secret that its caller has.
    @Test
    void noCallerPassesAllItsSecrets() {
        assertThat(Workflow.all()).isNotEmpty().allSatisfy(
                workflow -> assertThat(workflow.jobs().values())
                        .noneMatch(job -> "inherit".equals(job.get("secrets"))));
    }

    // Set for a whole workflow, it would reach the jobs that have no environment.
    @ParameterizedTest
    @ValueSource(strings = { "secrets.TF_DEPLOY_TOKEN", "secrets.MERGE_APP_PRIVATE_KEY" })
    void noWorkflowGivesTheSecretToAllItsJobs(final String secret) {
        assertThat(Workflow.all()).noneMatch(workflow -> workflow.common().toString().contains(secret));
    }

    /** The jobs that call a workflow and name the secret, as "file: job". */
    private static Map<String, Map<String, Object>> callers(final String secret) {
        final Map<String, Map<String, Object>> callers = new TreeMap<>();
        Workflow.all().forEach(workflow -> workflow.jobs().forEach((name, job) -> {
            if(job.containsKey("uses") && job.toString().contains("secrets." + secret)) {
                callers.put(workflow.name() + ": " + name, job);
            }
        }));
        return callers;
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
