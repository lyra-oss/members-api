package edu.lyra.members.api;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

/** What the build downloads and runs is pinned by its content: a tag or a URL can come to hold something else. */
class ImagePinsConsistencyTest extends InfrastructureFixture {

    private static final String MIGRATIONS = "infra/aws/modules/platform/compose.yml";
    private static final String BUILDER    = "src/buildpacks/compose.yml";
    private static final String SCANNERS   = "scripts/scanners/compose.yml";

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

    // Dependabot would propose the image of a newer JDK as any other update.
    @Test
    void theMigrationsRunWithTheJdkOfThePom() {
        assertThat(valueIn(MIGRATIONS, "-eclipse-temurin-(\\d+)@"))
                .isEqualTo(valueIn("pom.xml", "<java.version>(\\d+)</java.version>"));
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
