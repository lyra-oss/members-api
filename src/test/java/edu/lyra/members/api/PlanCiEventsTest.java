package edu.lyra.members.api;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

/** Which of the jobs that a change calls for scripts/plan-ci.sh runs on each event of ci.yml. */
class PlanCiEventsTest extends PlanCiFixture {

    @Test
    void aPushToMainAppliesTheInfrastructureThenTestsTheCodeAndPublishes() {
        assertThat(plan("full", Map.of("CI_MAIN_PUSH", "true"), "infra/auth0/main.tf"))
                .containsExactlyInAnyOrder("terraform", "java", "native", "analysis", "sonar", "push", "publish");
    }

    /** The image is pushed where it was tested, and becomes a version on main or by a release tag alone. */
    @Test
    void mainPublishesTheImageThatTheMergeQueueTestedAndBuildsItIfThereIsNone() {
        final String file = "src/main/java/A.java";
        assertThat(plan("queue", file)).contains("native", "push").doesNotContain("publish");

        assertThat(plan("full", Map.of("CI_MAIN_PUSH", "true", "CI_IMAGE_READY", "true"), file))
                .containsExactlyInAnyOrder("java", "analysis", "sonar", "publish");
        assertThat(plan("full", Map.of("CI_MAIN_PUSH", "true"), file))
                .containsExactlyInAnyOrder("java", "analysis", "sonar", "native", "push", "publish");
        assertThat(plan("full", file)).contains("native").doesNotContain("push", "publish");
    }

    @Test
    void theImageIsTestedAgainOnceTheInfrastructureHasChanged() {
        assertThat(plan("full", Map.of("CI_MAIN_PUSH", "true", "CI_IMAGE_READY", "true"), "infra/auth0/main.tf"))
                .contains("terraform", "native", "push", "publish");
    }

    @Test
    void theMergeQueueChecksWhatAPullRequestDoesButReportsNothing() {
        final String[] files = {"src/main/java/A.java", "infra/auth0/main.tf", ".github/workflows/ci.yml"};
        final Set<String> checks = new HashSet<>(plan("full", files));
        assertThat(checks).contains("analysis", "sonar");
        checks.removeAll(Set.of("analysis", "sonar"));
        checks.add("push");

        assertThat(plan("queue", files)).isEqualTo(checks)
                                        .containsExactlyInAnyOrder("lint", "dependency-scan", "terraform", "java",
                                                                   "native", "push", "mutation");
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
                                           "mutation", "push", "publish", "release");
    }

    @Test
    void aDependencyUpdateSkipsTheAnalysesButNotTheBuild() {
        assertThat(plan("full", Map.of("CI_DEPENDENCY_UPDATE", "true"), "pom.xml"))
                .containsExactlyInAnyOrder("dependency-scan", "java", "native");
        assertThat(plan("full", Map.of("CI_DEPENDENCY_UPDATE", "true"), "pom.xml", "src/test/k6/package-lock.json",
                        "infra/aws/modules/service/versions.tf", "postman/specs/members.yaml"))
                .contains("java").doesNotContain("analysis", "sonar");
    }

    /** The images that Dependabot updates in Compose files are versions that it writes too. */
    @Test
    void anUpdateOfAPinnedImageSkipsTheAnalyses() {
        assertThat(plan("full", Map.of("CI_DEPENDENCY_UPDATE", "true"), "src/buildpacks/compose.yml",
                        "infra/aws/modules/platform/compose.yml"))
                .contains("java", "native").doesNotContain("analysis", "sonar");
    }

    /** What it takes to make a new version work is analysed like any other change. */
    @ParameterizedTest
    @ValueSource(strings = { "src/main/java/A.java", "src/test/java/ATest.java",
                             "src/main/resources/db/migration/V1__a.sql", "scripts/scan-dependencies.sh" })
    void aDependencyUpdateThatChangesCodeIsAnalysedBySonarCloud(final String file) {
        assertThat(plan("full", Map.of("CI_DEPENDENCY_UPDATE", "true"), "pom.xml", file))
                .contains("java", "analysis", "sonar").doesNotContain("mutation");
    }

}
