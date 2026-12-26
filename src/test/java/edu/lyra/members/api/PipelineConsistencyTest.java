package edu.lyra.members.api;

import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** How the jobs of ci.yml wait for each other. */
class PipelineConsistencyTest extends InfrastructureFixture {

    private static final Map<String, Map<String, Object>> JOBS = Workflow.named("ci.yml").jobs();

    /** The one check that a pull request needs: a job it does not wait for could fail unseen. */
    @Test
    void theResultWaitsForEveryOtherJob() {
        final Set<String> others = new HashSet<>(JOBS.keySet());
        others.remove("result");

        assertThat(needs("result")).containsExactlyInAnyOrderElementsOf(others);
    }

    /** On main the tenant is changed first. Anywhere else Terraform changes nothing, and takes three minutes. */
    @Test
    void theImageWaitsForTerraformOnlyWhereItApplies() {
        assertThat(needs("native")).containsExactlyInAnyOrder("changes", "terraform");
        assertThat(condition("terraform")).endsWith("&& github.ref == 'refs/heads/main'");
        assertThat(condition("terraform-plan")).isEqualTo(
                condition("terraform").replace("github.ref == ", "github.ref != "));
    }

    @SuppressWarnings("unchecked")
    private static Collection<String> needs(final String job) {
        return (Collection<String>) JOBS.get(job).get("needs");
    }

    private static String condition(final String job) {
        return JOBS.get(job).get("if").toString();
    }

}
