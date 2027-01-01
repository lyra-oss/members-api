package edu.lyra.members.api.release;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * What scripts/plan-run.sh makes of a run on a release branch or tag. A person's push starts it, or the workflow that
 * makes the branch or the tag: what {@code GITHUB_TOKEN} pushes starts none.
 */
class PlanReleaseRunScriptTest extends PlanRunScriptFixture {

    @ParameterizedTest
    @CsvSource({"push, " + UNKNOWN, "workflow_dispatch, ''"})
    void aReleaseBranchRunsEverythingAndANewOneHasNothingBeforeIt(final String event, final String before) {
        final String branch = "release/v0.1.x";
        assertThat(this.plan("EVENT=" + event, "GITHUB_REF=refs/heads/" + branch, "BRANCH=" + branch,
                             "BEFORE=" + before))
                .contains("mode=full", "base=" + this.second, "java=true", "candidate=true", "publish=false");
    }

    @ParameterizedTest
    @CsvSource({"push, " + UNKNOWN, "workflow_dispatch, ''"})
    void aReleaseTagPublishesToThePackageOfTheReleases(final String event, final String before) {
        assertThat(this.plan("EVENT=" + event, "GITHUB_REF=refs/tags/v0.1.0", "BRANCH=v0.1.0", "BEFORE=" + before))
                .contains("mode=full", "base=" + this.second + "~1", "java=true", "release=true", "publish=true",
                          "candidate=false", "image=ghcr.io/lyra-oss/members-api");
    }

}
