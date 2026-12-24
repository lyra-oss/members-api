package edu.lyra.members.api;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Which jobs of ci.yml scripts/plan-ci.sh runs for which files: the one place that ties the pipeline's jobs to the
 * files they depend on. A file the script does not know must run everything, and a file that only some tests read
 * must run those tests. Tests run from the root of the repository.
 */
class PlanCiScriptTest {

    /** Absolute, so that no command is looked up on the PATH; the shebang of the script picks the interpreter. */
    private static final Path SCRIPT = Path.of("scripts", "plan-ci.sh").toAbsolutePath();
    private static final Set<String> CODE = Set.of("java", "native", "analysis");

    @Test
    void documentationAndAgentFilesRunNothingButTheDependencyScan() {
        assertThat(plan("full", "README.md", ".claude/CLAUDE.md", ".agents/skills/x/SKILL.md", "LICENSE",
                        ".github/dependabot.yml", ".github/snyk-fix-instructions.md"))
                .containsExactly("dependency-scan");
    }

    @Test
    void terraformFilesRunTheTerraformJobAndTheTestsThatReadThem() {
        assertThat(plan("full", "infra/auth0/main.tf", ".terraformignore"))
                .containsExactlyInAnyOrder("dependency-scan", "terraform", "infra-tests");
    }

    @Test
    void theFilesTheCodeAndTheInfrastructureShareRunBoth() {
        assertThat(plan("full", "security/permissions.json"))
                .containsExactlyInAnyOrder("dependency-scan", "lint", "terraform", "java", "native", "analysis");
    }

    @Test
    void theCollectionRunsItsOwnChecksAndNoOtherTest() {
        assertThat(plan("full", "postman/collections/members.json", ".postman/resources.yaml"))
                .containsExactlyInAnyOrder("dependency-scan", "api-artifacts");
    }

    @Test
    void k6DependenciesRunTheTypeCheckButItsScriptsRunTheBuild() {
        assertThat(plan("full", "src/test/k6/package-lock.json")).containsExactlyInAnyOrder("dependency-scan", "k6");
        assertThat(plan("full", "src/test/k6/smoke.ts")).contains("java", "native");
    }

    @Test
    void aWorkflowOutsideThePipelineIsOnlyLinted() {
        assertThat(plan("full", ".github/workflows/dependabot-fix.yml"))
                .containsExactlyInAnyOrder("dependency-scan", "lint");
    }

    @Test
    void thePipelineItselfRunsTheWholeBuild() {
        assertThat(plan("full", ".github/workflows/ci.yml", ".github/actions/setup-java-build/action.yml"))
                .containsExactlyInAnyOrder("dependency-scan", "lint", "java", "native", "analysis");
    }

    @Test
    void aBuildpackIsLintedAndTheImageBuiltWithIt() {
        assertThat(plan("full", "src/buildpacks/lambda-web-adapter/bin/build"))
                .containsExactlyInAnyOrder("dependency-scan", "lint", "java", "native", "analysis");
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
    void aPushToMainAppliesTheInfrastructureThenTestsTheCodeAndPublishes() {
        assertThat(plan("full", Map.of("CI_MAIN_PUSH", "true"), "infra/auth0/main.tf"))
                .containsExactlyInAnyOrder("dependency-scan", "terraform", "java", "native", "analysis", "publish");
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
    void aDependencyUpdateSkipsTheAnalysesButNotTheBuild() {
        assertThat(plan("full", Map.of("CI_DEPENDENCY_UPDATE", "true"), "pom.xml"))
                .containsExactlyInAnyOrder("dependency-scan", "java", "native");
    }

    @Test
    void everyTerraformFileRunsTheTerraformJob() throws IOException {
        try(Stream<Path> files = Files.walk(Path.of("infra"))) {
            final String[] paths = files.filter(Files::isRegularFile).map(Path::toString).toArray(String[]::new);
            assertThat(plan("full", paths)).contains("terraform");
        }
    }

    @Test
    void everyWorkflowButTheTwoOfThePipelineIsOnlyLinted() throws IOException {
        try(Stream<Path> files = Files.list(Path.of(".github/workflows"))) {
            final Set<String> others = files.map(Path::toString).filter(PlanCiScriptTest::isOutsideThePipeline)
                                            .collect(Collectors.toSet());
            assertThat(others).isNotEmpty().allSatisfy(
                    path -> assertThat(plan("full", path)).containsExactlyInAnyOrder("dependency-scan", "lint"));
        }
    }

    private static boolean isOutsideThePipeline(final String workflow) {
        return ! workflow.endsWith("/ci.yml") && ! workflow.endsWith("/terraform.yml");
    }

    private static Set<String> plan(final String mode, final String... files) {
        return plan(mode, Map.of(), files);
    }

    private static Set<String> plan(final String mode, final Map<String, String> environment, final String... files) {
        final ProcessBuilder builder = new ProcessBuilder(SCRIPT.toString());
        builder.environment().keySet().removeIf(name -> name.startsWith("CI_"));
        builder.environment().put("CI_MODE", mode);
        builder.environment().putAll(environment);
        builder.redirectError(ProcessBuilder.Redirect.INHERIT);
        try {
            final Process process = builder.start();
            try(OutputStream input = process.getOutputStream()) {
                input.write(String.join("\n", files).getBytes(StandardCharsets.UTF_8));
            }
            final String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            assertThat(process.waitFor()).as("exit code of plan-ci.sh for %s", Arrays.toString(files)).isZero();
            return output.lines().filter(line -> line.endsWith("=true")).map(line -> line.split("=")[0])
                         .collect(Collectors.toSet());
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        } catch(final InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

}
