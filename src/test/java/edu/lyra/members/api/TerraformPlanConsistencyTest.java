package edu.lyra.members.api;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

/** CI applies no Terraform without a plan that succeeded on the same commit. AWS is not covered yet. */
class TerraformPlanConsistencyTest
        extends InfrastructureFixture {

    private static final String REQUIRE = "./scripts/require-terraform-plan.sh";

    @ParameterizedTest
    @CsvSource({"terraform.yml, apply", "github-settings.yml, apply"})
    void anApplyFirstRequiresThePlan(final String workflow, final String job) {
        final List<String> commands = commandsOf(workflow, job);

        assertThat(commands).first().isEqualTo(REQUIRE);
        assertThat(commands).anyMatch(command -> command.contains("apply"));
        assertThat(Workflow.named(workflow).jobs().get(job).get("permissions").toString()).contains("checks=read");
    }

    @ParameterizedTest
    @ValueSource(strings = { "auth0-stack.sh plan", "\"$TEST_USERS\" plan", "\"$GITHUB_SETTINGS\" plan" })
    void whatMainAppliesIsPlanned(final String plan) {
        assertThat(commandsOf("terraform.yml", "plan")).anyMatch(command -> command.contains(plan));
    }

    // The queue's commit becomes main: its plan is the one that the apply asks for. Dependabot's changes are no less.
    @Test
    void thePlanRunsInThePullRequestAndInTheQueueWhoeverStartsIt() {
        assertThat(Workflow.named("terraform.yml").jobs().get("plan").get("if").toString())
                .contains("pull_request", "merge_group")
                .doesNotContain("dependabot");
    }

    // The script finds the check by the names of the two jobs.
    @Test
    void theScriptAsksForTheCheckThatThePlanMakes() {
        final Object caller = Workflow.named("ci.yml").jobs().get("terraform-plan").get("name");
        final Object job    = Workflow.named("terraform.yml").jobs().get("plan").get("name");

        assertThat(read("scripts/require-terraform-plan.sh")).contains("check_name='" + caller + " / " + job + "'");
    }

    @SuppressWarnings("unchecked")
    private static List<String> commandsOf(final String workflow, final String job) {
        return ((List<Map<String, Object>>) Workflow.named(workflow).jobs().get(job).get("steps"))
                .stream().filter(step -> step.containsKey("run")).map(step -> step.get("run").toString().strip())
                .toList();
    }

}
