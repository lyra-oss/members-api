package edu.lyra.members.api;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Which changes build the native image and test it, which takes twice as long as every other job: all but those
 * that neither the image nor a test against it can notice.
 */
class PlanCiImageTest extends PlanCiFixture {

    private static final Pattern OWN = Pattern.compile(
            "\\./(scripts/[\\w./-]+|\\.github/(?:actions|workflows)/[\\w.-]+)");

    @Test
    void aScriptOfTheReleaseAndItsTestRunTheJavaBuildAlone() {
        assertThat(plan("full", "scripts/release/Deploy.java", "scripts/CheckCoverage.java"))
                .containsExactlyInAnyOrder("dependency-scan", "java", "analysis", "sonar");
        assertThat(plan("full", ".github/actions/copy-release-image/action.yml", "scripts/plan-ci.sh"))
                .containsExactlyInAnyOrder("dependency-scan", "lint", "java", "analysis", "sonar");
    }

    @Test
    void aUnitTestRunsTheMutationTestsButNotTheImage() {
        assertThat(plan("full", "src/test/java/edu/lyra/members/api/kid/domain/KidTest.java",
                        "src/test/java/edu/lyra/members/api/release/Scripts.java"))
                .containsExactlyInAnyOrder("dependency-scan", "java", "analysis", "mutation", "sonar");
    }

    @Test
    void theContractTestRunsTheJavaBuildAlone() {
        assertThat(plan("full", "src/test/java/edu/lyra/members/api/contract/ApiContractTest.java",
                        "src/test/resources/contract/schemathesis.toml"))
                .containsExactlyInAnyOrder("dependency-scan", "java", "analysis", "sonar");
    }

    @Test
    void everyClassTheIntegrationTestsUseBuildsTheImage() {
        final Set<JavaClass> used = new HashSet<>();
        new ClassFileImporter().withImportOption(new ImportOption.OnlyIncludeTests())
                               .importPackages("edu.lyra.members.api").stream()
                               .filter(test -> test.getSimpleName().endsWith("IT"))
                               .forEach(test -> addWhatItUses(test, used));

        assertThat(used).extracting(JavaClass::getSimpleName).contains("KidIT", "Floci", "ScratchRepository");
        assertThat(used.stream().map(PlanCiImageTest::source).distinct())
                .isNotEmpty().allSatisfy(file -> assertThat(plan("full", file)).as(file).contains("native"));
    }

    @Test
    void whatElseTheIntegrationTestsReadBuildsTheImage() {
        assertThat(Set.of("src/test/resources/floci/trust/main.tf", "infra/aws/modules/service/function.tf",
                          "src/test/k6/smoke.ts", "src/main/java/A.java", "pom.xml", ".mvn/maven.config"))
                .isNotEmpty().allSatisfy(file -> assertThat(plan("full", file)).as(file).contains("native"));
    }

    @Test
    void whatTheJobsOfTheImageRunBuildsTheImage() {
        final Set<String> files = new TreeSet<>();
        Workflow.named("ci.yml").jobs().forEach((name, job) -> {
            if(Set.of("native", "publish").contains(name)) {
                addWhatItRuns(job.toString(), files);
            }
        });

        assertThat(files).contains("scripts/snyk-scan.sh", ".github/actions/setup-java-build/action.yml")
                         .allSatisfy(file -> assertThat(plan("full", file)).contains("native"));
    }

    @Test
    void aPushToMainThatCannotChangeTheImagePublishesNone() {
        assertThat(plan("full", Map.of("CI_MAIN_PUSH", "true"), "scripts/release/Deploy.java"))
                .contains("java").doesNotContain("native", "publish");
    }

    private static void addWhatItUses(final JavaClass user, final Set<JavaClass> used) {
        if(Files.exists(Path.of(source(user))) && used.add(user)) {
            user.getDirectDependenciesFromSelf()
                .forEach(dependency -> addWhatItUses(dependency.getTargetClass().getBaseComponentType(), used));
        }
    }

    private static String source(final JavaClass type) {
        return "src/test/java/" + type.getName().replaceFirst("\\$.*", "").replace('.', '/') + ".java";
    }

    /** The scripts, actions and workflows of this repository that a text names, and those that they name. */
    private static void addWhatItRuns(final String text, final Set<String> files) {
        OWN.matcher(text).results().map(PlanCiImageTest::file).filter(files::add)
           .forEach(file -> addWhatItRuns(InfrastructureFixture.read(file), files));
    }

    private static String file(final MatchResult match) {
        final String path = match.group(1);
        return Files.isDirectory(Path.of(path)) ? path + "/action.yml" : path;
    }

}
