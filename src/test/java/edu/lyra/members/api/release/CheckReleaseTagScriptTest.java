package edu.lyra.members.api.release;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

/** What scripts/CheckReleaseTag.java lets the tag of a release publish. */
class CheckReleaseTagScriptTest {

    private static final Path SCRIPT = Path.of("scripts", "CheckReleaseTag.java").toAbsolutePath();

    @TempDir
    private Path directory;

    private TinyRepository repository;

    @BeforeEach
    void aReleaseBranch() {
        this.repository = TinyRepository.in(this.directory);
        this.repository.commit("pom.xml", pom("0.1.0-SNAPSHOT"));
        this.repository.git("update-ref", "refs/remotes/origin/release/v0.1.x", "HEAD");
    }

    @Test
    void theVersionCommitOfAReleaseBranchPasses() {
        this.repository.commit("pom.xml", pom("0.1.0-RC2"));
        assertThat(this.check("v0.1.0-RC2").status()).isZero();
    }

    @Test
    void aTagThatIsNotTheVersionOrNoReleaseFails() {
        this.repository.commit("pom.xml", pom("0.1.0"));
        assertThat(this.check("v0.1.1").output()).contains("the version in pom.xml is 0.1.0");
        assertThat(this.check("v0.1.0-rc.1").output()).contains("A release tag is");
        assertThat(this.check("v0.1.0-SNAPSHOT").status()).isEqualTo(1);
    }

    @Test
    void aCommitThatNoReleaseBranchHoldsFails() {
        this.repository.commit("src/Other.java", "class Other {}");
        this.repository.commit("pom.xml", pom("0.1.0"));
        assertThat(this.check("v0.1.0").output()).contains("does not come from a release branch");
    }

    @Test
    void aTaggedCommitThatChangesMoreThanTheVersionFails() {
        this.repository.commit("src/Other.java", "class Other {}");
        assertThat(this.check("v0.1.0-SNAPSHOT").status()).isEqualTo(1);
        this.repository.git("reset", "--quiet", "--hard", "HEAD~1");
        this.repository.git("mv", "pom.xml", "other.xml");
        this.repository.commit("pom.xml", pom("0.1.0"));
        assertThat(this.check("v0.1.0").output()).contains("changes more than the version");
    }

    @Test
    void aPomThatDeclaresEntitiesIsNotRead() {
        this.repository.commit("pom.xml", "<!DOCTYPE project [<!ENTITY v \"0.1.0\">]>\n" + pom("&v;"));
        assertThat(this.check("v0.1.0").output()).contains("DOCTYPE is disallowed");
    }

    private static String pom(final String version) {
        return "<project><parent><version>9</version></parent><version>" + version + "</version></project>\n";
    }

    private TinyRepository.Result check(final String tag) {
        final String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        return this.repository.run(List.of(java, SCRIPT.toString(), tag));
    }

}
