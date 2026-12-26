package edu.lyra.members.api;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Which of the jobs that a change calls for scripts/plan-ci.sh runs on each event of ci.yml. */
class PlanCiEventsTest extends PlanCiFixture {

    @Test
    void aPushToMainAppliesTheInfrastructureThenTestsTheCodeAndPublishes() {
        assertThat(plan("full", Map.of("CI_MAIN_PUSH", "true"), "infra/auth0/main.tf"))
                .containsExactlyInAnyOrder("terraform", "java", "native", "analysis", "sonar", "publish");
    }

    @Test
    void theMergeQueueChecksWhatAPullRequestDoesButReportsNothing() {
        final String[] files = {"src/main/java/A.java", "infra/auth0/main.tf", ".github/workflows/ci.yml"};
        final Set<String> checks = new HashSet<>(plan("full", files));
        assertThat(checks).contains("analysis", "sonar");
        checks.removeAll(Set.of("analysis", "sonar"));

        assertThat(plan("queue", files)).isEqualTo(checks)
                                        .containsExactlyInAnyOrder("lint", "dependency-scan", "terraform", "java",
                                                                   "native", "mutation");
    }

    @Test
    void aPushToABranchWithoutAPullRequestRunsOnlyTheChecksThatNeedNoSecret() {
        assertThat(plan("quick", "src/main/java/A.java", "infra/auth0/main.tf", ".github/workflows/ci.yml"))
                .containsExactlyInAnyOrder("java", "terraform", "lint");
    }

    @Test
    void aPushToABranchWithAPullRequestRunsNothing() {
        assertThat(plan("skip", "src/main/java/A.java", "infra/auth0/main.tf")).isEmpty();
    }

    @Test
    void aPushToAReleaseBranchRunsEverythingAndMakesACandidateButPublishesNothing() {
        assertThat(plan("full", Map.of("CI_RELEASE_PUSH", "true"), "README.md"))
                .containsExactlyInAnyOrder("lint", "dependency-scan", "terraform", "java", "native", "analysis",
                                           "mutation", "candidate");
    }

    @Test
    void aReleaseTagRunsEverythingAndPublishesTheRelease() {
        assertThat(plan("full", Map.of("CI_RELEASE_TAG", "true"), "README.md"))
                .containsExactlyInAnyOrder("lint", "dependency-scan", "terraform", "java", "native", "analysis",
                                           "mutation", "publish", "release");
    }

    @Test
    void aDependencyUpdateSkipsTheAnalysesButNotTheBuild() {
        assertThat(plan("full", Map.of("CI_DEPENDENCY_UPDATE", "true"), "pom.xml"))
                .containsExactlyInAnyOrder("dependency-scan", "java", "native");
    }

}
