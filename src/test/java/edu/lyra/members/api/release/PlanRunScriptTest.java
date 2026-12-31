package edu.lyra.members.api.release;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** What scripts/plan-run.sh makes of the event that starts a run of ci.yml. */
class PlanRunScriptTest extends PlanRunScriptFixture {

    @Test
    void aPullRequestIsComparedWithItsBase() {
        assertThat(this.plan("EVENT=pull_request", "GITHUB_REF=refs/pull/1/merge", "BASE_REF=main", "BRANCH=topic"))
                .contains("mode=full", "base=origin/main", "terraform=true", "java=true", "sonar=true",
                          "publish=false");
    }

    @Test
    void aGroupOfTheMergeQueueIsComparedWithWhatItBuildsOn() {
        final String branch = "gh-readonly-queue/main/pr-1-" + this.first;
        assertThat(this.plan("EVENT=merge_group", "GITHUB_REF=refs/heads/" + branch, "BRANCH=" + branch,
                             "BEFORE=" + this.first))
                .contains("mode=queue", "base=" + this.first, "terraform=true", "java=false", "publish=false");
    }

    @Test
    void aPushToMainIsComparedWithWhatItReplaced() {
        assertThat(this.plan("EVENT=push", "GITHUB_REF=refs/heads/main", "BRANCH=main", "BEFORE=" + this.first))
                .contains("mode=full", "base=" + this.first, "terraform=true", "publish=true",
                          "image=ghcr.io/lyra-oss/members-api-snapshot");
    }

    @Test
    void mainTakesTheImageOfTheMergeQueueUnlessThereIsNoneOrGitHubCannotSay() {
        this.repository.commit("src/main/java/A.java", "three\n");
        final String commit = this.repository.git("rev-parse", "HEAD");
        final String[] push = {"EVENT=push", "GITHUB_REF=refs/heads/main", "BRANCH=main", "BEFORE=" + this.second,
                               "GITHUB_SHA=" + commit};
        this.repository.commands().add("gh", "echo true");
        assertThat(this.plan(push)).contains("java=true", "native=false", "publish=true");
        assertThat(this.repository.commands().calls()).last().asString()
                .contains("orgs/acme/packages/container/members-api-snapshot/versions", "sha-" + commit);

        this.repository.commands().add("gh", "echo false");
        assertThat(this.plan(push)).contains("native=true", "publish=true");

        this.repository.commands().add("gh", "exit 1");
        assertThat(this.plan(push)).contains("native=true", "publish=true");
    }

    @Test
    void aForcePushToMainIsComparedWithTheCommitBeforeIt() {
        assertThat(this.plan("EVENT=push", "GITHUB_REF=refs/heads/main", "BRANCH=main", "BEFORE=" + UNKNOWN))
                .contains("base=" + this.second + "~1", "terraform=true");
    }

    @Test
    void aBranchIsCheckedOnceByItsPullRequestIfItHasOne() {
        final String[] push = {"EVENT=push", "GITHUB_REF=refs/heads/topic", "BRANCH=topic"};
        this.repository.commands().add("gh", "echo 0");
        assertThat(this.plan(push)).contains("mode=quick", "terraform=true", "java=false");

        this.repository.commands().add("gh", "echo 1");
        assertThat(this.plan(push)).contains("mode=skip", "terraform=false");
        assertThat(this.repository.commands().calls()).last().asString().contains("head=acme:topic");
    }

    @Test
    void aBranchIsCheckedWhenGitHubCannotSayIfItHasAPullRequest() {
        this.repository.commands().add("gh", "exit 1");
        assertThat(this.plan("EVENT=push", "GITHUB_REF=refs/heads/topic", "BRANCH=topic")).contains("mode=quick");
    }

    @Test
    void aManualRunRunsEverything() {
        assertThat(this.plan("EVENT=workflow_dispatch", "GITHUB_REF=refs/heads/main", "BRANCH=main"))
                .contains("mode=full", "base=" + this.second + "~1", "java=true", "terraform=true", "publish=false");
    }

    @Test
    void anUpdateOfADependencyIsKnownByItsAuthorOrItsBranch() {
        final String[] pullRequest = {"EVENT=pull_request", "GITHUB_REF=refs/pull/1/merge", "BASE_REF=main"};
        assertThat(this.plan(with(pullRequest, "BRANCH=security/fix-1"))).contains("dependency-update=true");
        assertThat(this.plan(with(pullRequest, "BRANCH=x", "GITHUB_ACTOR=dependabot[bot]")))
                .contains("dependency-update=true");
        assertThat(this.plan(with(pullRequest, "BRANCH=x"))).contains("dependency-update=false");
    }

    // Without its commits it must not pass for a change that needs no job.
    @Test
    void aRunThatCannotBePlannedFails() {
        assertThat(this.run("GITHUB_REF=refs/heads/main", "BRANCH=main").status()).isNotZero();
    }

    private static String[] with(final String[] variables, final String... more) {
        return Stream.concat(Stream.of(variables), Stream.of(more)).toArray(String[]::new);
    }

}
