package edu.lyra.members.api.release;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Which versions scripts/release/Release.java gives a cut, a candidate and a final release. */
class ReleaseScriptTest extends ReleaseScriptFixture {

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
        this.repository.commit("pom.xml", TinyRepository.pom("0.1.0"));
        assertThat(this.release("candidate").status()).isEqualTo(1);
    }

    @Test
    void aPomThatDeclaresEntitiesIsNotRead() {
        this.repository.commit("pom.xml", "<!DOCTYPE project [<!ENTITY v \"0.1.0\">]>\n"
                                          + TinyRepository.pom("&v;-SNAPSHOT"));
        assertThat(this.release("cut").output()).contains("DOCTYPE is disallowed");
    }

}
