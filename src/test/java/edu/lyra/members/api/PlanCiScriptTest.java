package edu.lyra.members.api;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Which jobs of ci.yml scripts/plan-ci.sh runs for which files: the one place that ties the pipeline's jobs to the
 * files they depend on. A file the script does not know must run everything, and a file that only some tests read
 * must run those tests.
 */
class PlanCiScriptTest extends PlanCiFixture {

    private static final Set<String> CODE = Set.of("java", "native", "analysis", "mutation", "sonar");

    @Test
    void documentationAndAgentFilesRunNothing() {
        assertThat(plan("full", "README.md", ".claude/CLAUDE.md", ".agents/skills/x/SKILL.md", "LICENSE",
                        ".github/vulnerability-fix-instructions.md"))
                .isEmpty();
    }

    // DependabotAutomationConsistencyTest reads it.
    @Test
    void theEcosystemsOfDependabotRunTheTestsThatReadThem() {
        assertThat(plan("full", ".github/dependabot.yml")).containsExactlyInAnyOrder("lint", "infra-tests");
    }

    /** The scan for secrets is a step of the job that plans the run, which every change has. */
    @Test
    void whatTheScanForSecretsAcceptsRunsNothingElse() {
        assertThat(plan("full", ".gitleaks.toml")).isEmpty();
    }

    @Test
    void theImagesOfTheScannersAreCheckedWithTheWorkflows() {
        assertThat(plan("queue", "scripts/scanners/compose.yml")).containsExactlyInAnyOrder("lint", "infra-tests");
        // SonarCloud analyses the scripts, and its analysis is a step of "java".
        assertThat(plan("full", "scripts/scanners/compose.yml"))
                .containsExactlyInAnyOrder("lint", "java", "analysis", "sonar");
    }

    @Test
    void terraformFilesRunTheTerraformJobAndTheTestsThatReadThem() {
        assertThat(plan("full", "infra/auth0/access-model.yaml", ".terraformignore"))
                .containsExactlyInAnyOrder("terraform", "infra-tests");
    }

    /** SonarCloud analyses them (sonar.sources), and its analysis is a step of "java". */
    @ParameterizedTest
    @ValueSource(strings = { "infra/auth0/main.tf", "infra/auth0/modules/tenant/actions/post-login.js" })
    void theSourcesOfTheInfrastructureAreAnalysedToo(final String file) {
        assertThat(plan("full", file)).containsExactlyInAnyOrder("terraform", "java", "analysis", "sonar");
    }

    @Test
    void theModuleTheIntegrationTestsDeployWithRunsThemToo() {
        assertThat(plan("full", "infra/aws/modules/service/function.tf"))
                .containsExactlyInAnyOrder("terraform", "java", "native", "analysis", "sonar");
    }

    @Test
    void theFilesTheCodeAndTheInfrastructureShareRunBoth() {
        assertThat(plan("full", "security/permissions.json"))
                .containsExactlyInAnyOrder("lint", "terraform", "java", "native", "analysis", "mutation", "sonar");
    }

    @Test
    void theCollectionRunsItsOwnChecksAndNoOtherTest() {
        assertThat(plan("full", "postman/collections/members.json", ".postman/resources.yaml"))
                .containsExactly("api-artifacts");
    }

    @Test
    void k6DependenciesRunTheTypeCheckAndTheArtifactsButItsScriptsRunTheBuild() {
        assertThat(plan("full", "src/test/k6/package-lock.json")).containsExactlyInAnyOrder("k6", "api-artifacts");
        assertThat(plan("full", "src/test/k6/smoke.ts")).contains("java", "native");
    }

    @Test
    void aWorkflowOutsideThePipelineIsLintedAnalysedAndTestedButBuildsNoImage() {
        assertThat(plan("full", ".github/workflows/dependabot-fix.yml"))
                .containsExactlyInAnyOrder("lint", "java", "analysis", "sonar");
        // Where nothing is analysed, the tests that read it are enough.
        assertThat(plan("queue", ".github/workflows/dependabot-fix.yml"))
                .containsExactlyInAnyOrder("lint", "infra-tests");
    }

    @Test
    void thePipelineItselfRunsTheWholeBuild() {
        assertThat(plan("full", ".github/workflows/publish.yml", ".github/actions/setup-java-build/action.yml"))
                .containsExactlyInAnyOrder("lint", "java", "native", "analysis", "mutation", "sonar");
    }

    @Test
    void aBuildpackIsLintedAndTheImageBuiltWithIt() {
        assertThat(plan("full", "src/buildpacks/lambda-web-adapter/bin/build"))
                .containsExactlyInAnyOrder("lint", "java", "native", "analysis", "sonar");
    }

    @Test
    void onlyWhatCanBringAVulnerabilityScansTheDependencies() {
        assertThat(plan("full", "pom.xml")).contains("dependency-scan");
        assertThat(plan("full", ".grype.yaml")).containsExactly("dependency-scan");
        assertThat(plan("full", "scripts/scan-dependencies.sh")).contains("dependency-scan", "java");
        assertThat(plan("full", "src/main/java/A.java")).contains("java").doesNotContain("dependency-scan");
    }

    @Test
    void aFileNobodyThoughtOfRunsTheWholeBuild() {
        assertThat(plan("full", "pom.xml", "some/new/file.txt")).containsAll(CODE).doesNotContain("lint", "terraform");
    }

    @Test
    void anEmptyOrUnknownChangeRunsEverythingTheBuildHas() {
        assertThat(plan("full")).containsAll(CODE).contains("lint", "terraform");
        assertThat(plan("full", "*")).containsAll(CODE).contains("lint", "terraform");
    }

    @Test
    void everyTerraformFileRunsTheTerraformJob() throws IOException {
        try(Stream<Path> files = Files.walk(Path.of("infra"))) {
            final String[] paths = files.filter(Files::isRegularFile).map(Path::toString).toArray(String[]::new);
            assertThat(plan("full", paths)).contains("terraform");
        }
    }

    @Test
    void everyWorkflowButThoseOfThePipelineBuildsNoImage() throws IOException {
        try(Stream<Path> files = Files.list(Path.of(".github/workflows"))) {
            final Set<String> others = files.map(Path::toString).filter(PlanCiScriptTest::isOutsideThePipeline)
                                            .collect(Collectors.toSet());
            assertThat(others).isNotEmpty().allSatisfy(
                    path -> assertThat(plan("full", path)).doesNotContain("native", "mutation", "publish"));
        }
    }

    private static boolean isOutsideThePipeline(final String workflow) {
        return Stream.of("/ci.yml", "/publish.yml", "/terraform.yml", "/github-settings.yml").noneMatch(workflow::endsWith);
    }

}
