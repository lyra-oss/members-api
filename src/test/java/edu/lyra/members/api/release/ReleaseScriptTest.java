package edu.lyra.members.api.release;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

/** Which versions scripts/Release.java gives a cut, a candidate and a final release. */
class ReleaseScriptTest {

    private static final Path SCRIPT = Path.of("scripts", "Release.java").toAbsolutePath();

    @TempDir
    private Path directory;

    private TinyRepository repository;

    @BeforeEach
    void aReleaseBranch() {
        this.repository = TinyRepository.in(this.directory);
        this.repository.commit("pom.xml", pom("0.1.0-SNAPSHOT"));
    }

    @Test
    void aCutNamesTheBranchAndMovesMainToTheNextMinorVersion() {
        assertThat(this.release("cut").output().lines())
                .containsExactly("branch=release/v0.1.x", "next=0.2.0-SNAPSHOT");
    }

    @Test
    void theFirstCandidateIsRC1AndTheSameCommitGetsNoSecondOne() {
        assertThat(this.release("candidate").output().lines())
                .containsExactly("version=0.1.0-RC1", "development=0.1.0-SNAPSHOT");
        this.tagBesideTheBranch("v0.1.0-RC1");
        assertThat(this.release("candidate").output()).isEmpty();
    }

    @Test
    void aChangeGetsTheNextCandidateByNumber() {
        this.tagBesideTheBranch("v0.1.0-RC9");
        this.tagBesideTheBranch("v0.1.0-RC10");
        this.repository.commit("src/Fix.java", "class Fix {}");
        assertThat(this.release("candidate").output()).startsWith("version=0.1.0-RC11");
    }

    @Test
    void theFinalVersionNeedsTheLastCandidateToBeThisCommit() {
        assertThat(this.release("final").output()).contains("has no release candidate yet");
        this.tagBesideTheBranch("v0.1.0-RC1");
        assertThat(this.release("final").output().lines())
                .containsExactly("version=0.1.0", "development=0.1.0-SNAPSHOT", "next=0.1.1-SNAPSHOT");
        this.repository.commit("src/Fix.java", "class Fix {}");
        assertThat(this.release("final").output()).contains("The branch changed after 0.1.0-RC1");
    }

    @Test
    void aReleasedVersionGetsNoCandidateAndNoSecondRelease() {
        this.tagBesideTheBranch("v0.1.0");
        assertThat(this.release("candidate").output()).isEmpty();
        assertThat(this.release("final").output()).contains("0.1.0 is released already");
    }

    @Test
    void aVersionThatIsNoSnapshotFails() {
        this.repository.commit("pom.xml", pom("0.1.0"));
        assertThat(this.release("candidate").status()).isEqualTo(1);
    }

    @Test
    void aPomThatDeclaresEntitiesIsNotRead() {
        this.repository.commit("pom.xml", "<!DOCTYPE project [<!ENTITY v \"0.1.0\">]>\n" + pom("&v;-SNAPSHOT"));
        assertThat(this.release("cut").output()).contains("DOCTYPE is disallowed");
    }

    // As "mvnw release:prepare" leaves it: the tag one commit ahead of the branch, which stays where it was.
    private void tagBesideTheBranch(final String tag) {
        this.repository.git("commit", "--quiet", "--allow-empty", "--message", "release " + tag);
        this.repository.git("tag", tag);
        this.repository.git("reset", "--quiet", "--hard", "HEAD~1");
    }

    private static String pom(final String version) {
        return "<project><version>" + version + "</version></project>\n";
    }

    private TinyRepository.Result release(final String stage) {
        final String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        return this.repository.run(List.of(java, SCRIPT.toString(), stage));
    }

}
