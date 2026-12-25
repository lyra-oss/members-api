package edu.lyra.members.api.release;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

/** What scripts/Bugfix.java accepts, and the branch it asks GitHub for. */
class BugfixScriptTest {

    private static final Path   SCRIPT = Path.of("scripts", "Bugfix.java").toAbsolutePath();
    private static final String POM    = "<project><version>%s</version><scm><tag>%s</tag></scm></project>\n";

    @TempDir
    private Path directory;

    @TempDir
    private Path tools;

    private TinyRepository repository;

    @BeforeEach
    void aReleasedVersion() {
        this.repository = TinyRepository.in(this.directory);
        this.repository.commit("pom.xml", POM.formatted("0.1.0", "v0.1.0"));
        this.repository.git("tag", "v0.1.0");
    }

    @Test
    void theBranchTakesTheNextPatchVersionOfTheReleaseItStartsFrom() {
        assertThat(this.bugfix("plan", "ABC-123", "0.1.0").output().lines())
                .containsExactly("branch=bugfix/ABC-123", "tag=v0.1.0", "next=0.1.1-SNAPSHOT",
                                 "into=release/v0.1.x");
    }

    @Test
    void aTicketThatIsNoBranchNameAndAVersionThatIsNotReleasedAreRefused() {
        assertThat(this.bugfix("plan", "a..b", "0.1.0").output()).contains("is no ticket ID");
        assertThat(this.bugfix("plan", "7", "0.2.0").output()).contains("is no released version");
        this.repository.git("tag", "v0.1.0-RC1");
        assertThat(this.bugfix("plan", "7", "0.1.0-RC1").output()).contains("is no released version");
        assertThat(this.bugfix("create", "a..b", "0.1.0").output()).contains("is no ticket ID");
    }

    @Test
    void aReleaseThatHasALaterPatchIsRefused() {
        this.repository.git("tag", "v0.1.1");
        assertThat(this.bugfix("plan", "7", "0.1.0").output()).contains("0.1.1 is released already");
    }

    @Test
    void theBranchStartsAtTheTagWithAnScmTagOfItsOwn() throws IOException {
        this.repository.commit("src/Later.java", "class Later {}");
        Files.writeString(this.directory.resolve("pom.xml"), POM.formatted("0.1.1-SNAPSHOT", "v0.1.0"));

        final TinyRepository.Result result = this.bugfix("create", "7", "0.1.0");

        assertThat(result.status()).as(result.output()).isZero();
        final String tagged = this.repository.run(List.of("git", "rev-parse", "v0.1.0")).output().strip();
        final String pom = POM.formatted("0.1.1-SNAPSHOT", "HEAD");
        assertThat(Files.readAllLines(this.tools.resolve("calls"))).satisfiesExactly(
                ref -> assertThat(ref).isEqualTo("api repos/acme/api/git/refs -f ref=refs/heads/bugfix/7 -f sha="
                                                 + tagged),
                commit -> assertThat(commit).contains("contents/pom.xml", "branch=bugfix/7", "content="
                        + Base64.getEncoder().encodeToString(pom.getBytes(StandardCharsets.UTF_8))));
    }

    @Test
    void aPomThatDoesNotNameTheTagIsNotCommitted() {
        this.repository.commit("pom.xml", POM.formatted("0.1.1-SNAPSHOT", "HEAD"));
        assertThat(this.bugfix("create", "7", "0.1.0").output()).contains("does not hold <tag>v0.1.0</tag>");
        assertThat(this.tools.resolve("calls")).doesNotExist();
    }

    private TinyRepository.Result bugfix(final String... arguments) {
        final String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        return this.repository.runWithRecordedGh(
                Stream.concat(Stream.of(java, SCRIPT.toString()), Stream.of(arguments)).toList(), this.tools);
    }

}
