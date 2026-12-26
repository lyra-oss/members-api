package edu.lyra.members.api.release;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** When a release branch that moved on to its next patch version has a candidate to make. */
class ReleaseScriptNextPatchTest extends ReleaseScriptFixture {

    // As "release:update-versions" does it, which also lays the pom out its own way.
    private static final String MOVED = TinyRepository.pom("0.1.1-SNAPSHOT").replace("<project>", "<project\n>");

    @BeforeEach
    void theFirstVersionIsReleased() {
        this.tagBesideTheBranch("v0.1.0");
    }

    @Test
    void theMoveOfTheVersionAloneGetsNoCandidateButAFixAfterItDoes() {
        this.repository.commit("pom.xml", MOVED);
        assertThat(this.release("candidate").output()).isEmpty();
        this.repository.commit("src/Fix.java", "class Fix {}");
        assertThat(this.release("candidate").output()).startsWith("version=0.1.1-RC1");
    }

    @Test
    void aPomThatChangedMoreThanItsVersionGetsACandidate() {
        this.repository.commit("pom.xml", MOVED.replace("</project>", "<name/></project>"));
        assertThat(this.release("candidate").output()).startsWith("version=0.1.1-RC1");
    }

}
