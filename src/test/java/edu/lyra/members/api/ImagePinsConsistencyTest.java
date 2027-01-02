package edu.lyra.members.api;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * What the build downloads and runs is pinned by its content: a tag or a URL can come to hold something else. And
 * whatever chooses a Java or GraalVM version chooses the project's.
 */
class ImagePinsConsistencyTest extends InfrastructureFixture {

    // A new major version is a decision of the owner: it changes here, and then wherever these tests say.
    private static final String JAVA = "25";

    private static final String MIGRATIONS = "infra/aws/modules/platform/compose.yml";
    private static final String BUILDER    = "src/buildpacks/compose.yml";
    private static final String SCANNERS   = "scripts/scanners/compose.yml";

    // The inputs of a step that installs a JDK, up to the next step.
    private static final Pattern SETUP_JAVA = Pattern.compile("actions/setup-java@\\S+((?:\\n(?! *- ).*)*)");

    @ParameterizedTest
    @ValueSource(strings = {MIGRATIONS, BUILDER, SCANNERS})
    void everyImageIsPinnedByATagAndADigest(final String compose) {
        assertThat(read(compose).lines().filter(line -> line.strip().startsWith("image:")))
                .isNotEmpty().allMatch(line -> line.matches(" +image: [^:@ ]+:[\\w.-]+@sha256:[0-9a-f]{64}"));
    }

    // A file that it is not told of stays at its version for ever.
    @ParameterizedTest
    @ValueSource(strings = {MIGRATIONS, BUILDER, SCANNERS})
    void dependabotUpdatesEveryImage(final String compose) {
        final String directory = "/" + compose.substring(0, compose.lastIndexOf('/'));

        assertThat(read(".github/dependabot.yml")).contains("- \"%s\"".formatted(directory));
    }

    @Test
    void thePomBuildsWithTheJavaOfTheProject() {
        assertThat(valueIn("pom.xml", "<java.version>(.+)</java.version>")).isEqualTo(JAVA);
        assertThat(valueIn("pom.xml", "<BP_JVM_VERSION>(.+)</BP_JVM_VERSION>")).isEqualTo("${java.version}");
    }

    @Test
    void everyJobInstallsTheGraalVmOfTheProject() throws IOException {
        try(Stream<Path> files = Files.walk(Path.of(".github"))) {
            assertThat(files.filter(Files::isRegularFile)
                            .map(file -> read(file.toString()))
                            .flatMap(text -> SETUP_JAVA.matcher(text).results())
                            .map(step -> step.group(1)))
                    .isNotEmpty()
                    .allMatch(inputs -> inputs.contains("java-version: '%s'".formatted(JAVA))
                                        && inputs.contains("distribution: 'graalvm'"));
        }
    }

    // Dependabot would propose the image of a newer JDK as any other update.
    @Test
    void theImagesRunTheJavaOfTheProject() {
        assertThat(valueIn(MIGRATIONS, "image: maven:\\d+-eclipse-temurin-(\\d+)@")).isEqualTo(JAVA);
        assertThat(valueIn("src/test/java/edu/lyra/members/api/environment/ApplicationContainer.java",
                           "\"eclipse-temurin:(\\d+)-")).isEqualTo(JAVA);
    }

    // The first version that it ignores is the one above the project's.
    @Test
    void dependabotProposesNoOtherJava() {
        final int next = Integer.parseInt(JAVA) + 1;

        assertThat(read(".github/dependabot.yml"))
                .contains("versions: [ \">= 3.%1$d, < 4\", \">= 4.%1$d, < 5\" ]".formatted(next));
    }

    // Terraform names the copy of Amazon, whose tags it refuses to list to Dependabot: Docker Hub does not.
    @Test
    void theMigrationsImageIsNamedAsDockerHubNamesIt() {
        assertThat(read(MIGRATIONS)).contains("image: maven:");
    }

    @Test
    void theImageIsBuiltWithThePinnedBuilder() {
        assertThat(Workflow.named("ci.yml").jobs().get("native").toString())
                .contains(BUILDER, "-Dspring-boot.build-image.builder=\"$BUILDER\"")
                .doesNotContain("paketobuildpacks/");
    }

    // The wrapper checks it after each download, so a new URL without its checksum fails every build.
    @Test
    void theMavenDistributionIsPinnedByItsChecksum() {
        assertThat(valueIn(".mvn/wrapper/maven-wrapper.properties", "distributionSha256Sum=(\\S+)"))
                .matches("[0-9a-f]{64}");
    }

}
