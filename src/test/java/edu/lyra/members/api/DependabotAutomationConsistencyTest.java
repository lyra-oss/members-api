package edu.lyra.members.api;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.yaml.snakeyaml.Yaml;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * What acts on Dependabot's pull requests finds them by the branch that Dependabot names. It acts on nothing, and fails
 * nowhere, when it looks for a branch or a field that there is not.
 */
class DependabotAutomationConsistencyTest
        extends InfrastructureFixture {

    // The directory of Dependabot's branches, where it is not the name of the ecosystem.
    private static final Map<String, String> BRANCHES = Map.of("docker-compose", "docker_compose",
                                                               "github-actions", "github_actions",
                                                               "npm", "npm_and_yarn");

    @Test
    void theUpdatesOfEveryEcosystemGoToTheMergeQueue() {
        final String autoMerge = read(".github/workflows/dependabot-auto-merge.yml");

        assertThat(ecosystems()).isNotEmpty().allSatisfy(ecosystem -> assertThat(autoMerge).contains(
                "head_branch, 'dependabot/%s/')".formatted(BRANCHES.getOrDefault(ecosystem, ecosystem))));
    }

    // The comment with which zizmor accepts "workflow_run" covers the whole "on" block: it would accept a
    // "pull_request_target" there too.
    @ParameterizedTest
    @ValueSource(strings = { "dependabot-auto-merge.yml", "dependabot-fix.yml" })
    void aWorkflowThatMayUseADangerousTriggerStartsAfterCiAlone(final String workflow) {
        assertThat(Workflow.named(workflow).triggers()).containsOnlyKeys("workflow_run");
    }

    // It says who started it in "actor" and "triggering_actor". A condition on "user" is never true.
    @Test
    void noWorkflowAsksARunForAUser() {
        assertThat(Workflow.all()).noneMatch(workflow -> workflow.jobs().toString().contains("workflow_run.user"));
    }

    @SuppressWarnings("unchecked")
    private static List<String> ecosystems() {
        final Map<String, Object> dependabot = new Yaml().load(read(".github/dependabot.yml"));
        return ((List<Map<String, Object>>) dependabot.get("updates"))
                .stream().map(update -> (String) update.get("package-ecosystem")).toList();
    }

}
