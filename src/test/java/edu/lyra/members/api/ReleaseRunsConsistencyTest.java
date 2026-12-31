package edu.lyra.members.api;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The runs that the workflows of a release start. They use {@code GITHUB_TOKEN}: what it pushes starts none, and the
 * checks of a pull request that it opens wait for a person.
 */
class ReleaseRunsConsistencyTest
        extends InfrastructureFixture {

    private static final String  OPEN  = "open-pull-request.yml";
    private static final Pattern INPUT = Pattern.compile("inputs\\[(\\w+)]=");

    // Without it a new release branch makes no candidate, and nothing publishes the tag.
    @ParameterizedTest
    @CsvSource({
            ".github/workflows/release-cut.yml,           gh api \"repos/$GITHUB_REPOSITORY/git/refs\", $BRANCH",
            ".github/actions/push-release-tag/action.yml, git push,                                   $TAG",
    })
    void whatMakesAReleaseBranchOrTagThenStartsItsRun(final String file, final String makes, final String ref) {
        assertThat(read(file)).containsSubsequence(makes, "gh workflow run ci.yml --ref \"" + ref + "\"");
        assertThat(Workflow.named("ci.yml").triggers()).containsKey("workflow_dispatch");
    }

    @Test
    void aPullRequestIsAskedForWithTheInputsThatItsWorkflowTakes() {
        final String script = read("scripts/release/GitHub.java");
        final List<String> sent = INPUT.matcher(script).results().map(input -> input.group(1)).toList();
        final Map<?, ?> trigger = (Map<?, ?>) Workflow.named(OPEN).triggers().get("workflow_dispatch");

        assertThat(script).contains("/actions/workflows/" + OPEN + "/dispatches\", \"-f\", \"ref=main\"");
        assertThat(((Map<?, ?>) trigger.get("inputs")).keySet()).extracting(Object::toString)
                                                                .containsExactlyInAnyOrderElementsOf(sent);
    }

}
