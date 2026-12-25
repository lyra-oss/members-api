package edu.lyra.members.api.release;

import java.nio.file.Path;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * What {@code ./mvnw release:prepare} does with the settings in the pom, run on a copy of the project: nothing else
 * runs them before a release does, and an update of the plugin could change what they mean.
 */
class ReleaseSettingsIT {

    private static final String TAG = "v0.1.0-RC1";

    @TempDir
    private static Path directory;

    private static ScratchRepository repository;
    private static String            published;

    @BeforeAll
    static void releaseACandidate() throws Exception {
        repository = new ScratchRepository(directory);
        published  = repository.origin("rev-parse", "main");
        repository.maven("release:prepare", "-DreleaseVersion=0.1.0-RC1", "-DdevelopmentVersion=0.1.0-SNAPSHOT");
    }

    @Test
    void theTagIsNamedForTheVersionAndHoldsIt() throws Exception {
        assertThat(repository.git("tag", "--list")).isEqualTo(TAG);
        assertThat(repository.git("show", TAG + ":pom.xml"))
                .contains("<version>0.1.0-RC1</version>", "<tag>" + TAG + "</tag>");
    }

    @Test
    void theBranchStaysAtItsSnapshot() throws Exception {
        assertThat(repository.git("show", "HEAD:pom.xml")).contains("<version>0.1.0-SNAPSHOT</version>");
    }

    @Test
    void theCommitsFollowTheConvention() throws Exception {
        assertThat(repository.git("log", "--format=%s", published + "..HEAD").lines())
                .hasSize(2).allMatch(subject -> subject.startsWith("build(release): "));
    }

    @Test
    void nothingIsPushed() throws Exception {
        assertThat(repository.origin("rev-parse", "main")).isEqualTo(published);
        assertThat(repository.origin("tag", "--list")).isEmpty();
    }

    @Test
    void whatThePluginLeavesBehindIsNeverCommitted() throws Exception {
        assertThat(directory.resolve("work").resolve("release.properties")).exists();
        assertThat(repository.git("status", "--porcelain")).isEmpty();
    }

}
