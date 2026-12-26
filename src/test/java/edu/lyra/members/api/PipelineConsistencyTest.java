package edu.lyra.members.api;

import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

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

    /** The queue waits for both, and gives up on a pull request whose check nobody reports. */
    @ParameterizedTest
    @CsvSource({"ci.yml, result, CI result", "pr-title.yml, check-title, Check pull request title"})
    void theMergeQueueGetsEveryCheckThatMainRequires(final String file, final String job, final String check) {
        final Workflow workflow = Workflow.named(file);

        assertThat(workflow.triggers()).containsKeys("pull_request", "merge_group");
        assertThat(workflow.jobs().get(job).get("name").toString()).contains(check);
    }

    /** A push has another name for it: its commit can also be the head of a pull request, which it must not pass. */
    @Test
    void theResultHasTheRequiredNameInAPullRequestAndInTheQueueOnly() {
        assertThat(JOBS.get("result").get("name").toString()).isEqualTo(
                "${{ contains(fromJSON('[\"pull_request\", \"merge_group\"]'), github.event_name) && 'CI result' "
                + "|| 'CI result (branch)' }}");
    }

    /** Its branches start a push as well, which would run everything twice. */
    @Test
    void aPushOfTheMergeQueueStartsNoOtherRun() {
        assertThat(Workflow.named("ci.yml").triggers().get("push").toString()).contains("!gh-readonly-queue/**");
    }

    /** The job of the image may be skipped, so that no job failed is all that says the image was tested. */
    @Test
    void nothingIsPublishedIfAnyJobBeforeItFailed() {
        assertThat(needs("publish")).contains("terraform", "terraform-plan", "java", "native");
        assertThat(condition("publish")).contains("!contains(needs.*.result, 'failure')",
                                                  "!contains(needs.*.result, 'cancelled')",
                                                  "needs.java.result == 'success'");
    }

    @SuppressWarnings("unchecked")
    private static Collection<String> needs(final String job) {
        return (Collection<String>) JOBS.get(job).get("needs");
    }

    private static String condition(final String job) {
        return JOBS.get(job).get("if").toString();
    }

}
