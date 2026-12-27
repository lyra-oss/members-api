package edu.lyra.members.api;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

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
                        ".github/dependabot.yml", ".github/vulnerability-fix-instructions.md"))
                .isEmpty();
    }

    @Test
    void terraformFilesRunTheTerraformJobAndTheTestsThatReadThem() {
        assertThat(plan("full", "infra/auth0/main.tf", ".terraformignore"))
                .containsExactlyInAnyOrder("terraform", "infra-tests");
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
    void k6DependenciesRunTheTypeCheckButItsScriptsRunTheBuild() {
        assertThat(plan("full", "src/test/k6/package-lock.json")).containsExactly("k6");
        assertThat(plan("full", "src/test/k6/smoke.ts")).contains("java", "native");
    }

    @Test
    void aWorkflowOutsideThePipelineIsLintedAndHeldToWhatTheTestsAskOfIt() {
        assertThat(plan("full", ".github/workflows/dependabot-fix.yml"))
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
    void everyWorkflowButThoseOfThePipelineRunsNoBuild() throws IOException {
        try(Stream<Path> files = Files.list(Path.of(".github/workflows"))) {
            final Set<String> others = files.map(Path::toString).filter(PlanCiScriptTest::isOutsideThePipeline)
                                            .collect(Collectors.toSet());
            assertThat(others).isNotEmpty().allSatisfy(
                    path -> assertThat(plan("full", path)).containsExactlyInAnyOrder("lint", "infra-tests"));
        }
    }

    private static boolean isOutsideThePipeline(final String workflow) {
        return Stream.of("/ci.yml", "/publish.yml", "/terraform.yml", "/github-settings.yml").noneMatch(workflow::endsWith);
    }

}
