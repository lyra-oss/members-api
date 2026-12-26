package edu.lyra.members.api.release;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Which changes of the API scripts/check-api-compatibility.sh refuses. What breaks a client is for oasdiff to say: a
 * fake one answers here.
 */
class CheckApiCompatibilityScriptTest {

    private static final Path SCRIPT = Path.of("scripts", "check-api-compatibility.sh").toAbsolutePath();

    private static final String SPECIFICATION = "postman/specs/Lyra Members API/index.json";

    private TinyRepository repository;

    @BeforeEach
    void anApiWithAChange(@TempDir final Path directory) {
        this.repository = TinyRepository.in(directory);
        this.repository.commit(SPECIFICATION, specification("v0", "before"));
        this.repository.git("switch", "--quiet", "--create", "change");
        this.repository.commit(SPECIFICATION, specification("v0", "after"));
    }

    @Test
    void aChangeThatBreaksNoClientPasses() {
        this.oasdiffExitsWith(0);
        assertThat(this.check().status()).isZero();
    }

    @Test
    void theSpecificationIsComparedWithTheOneTheChangeStartedFrom() {
        this.repository.git("switch", "--quiet", "main");
        this.repository.commit(SPECIFICATION, specification("v0", "someone else's"));
        this.repository.git("switch", "--quiet", "change");
        this.repository.commands().add("oasdiff", "cat \"$4\" \"$5\"");
        assertThat(this.check().output()).contains("before", "after").doesNotContain("someone else's");
    }

    @Test
    void aChangeThatBreaksClientsFails() {
        this.oasdiffExitsWith(1);
        final TinyRepository.Result result = this.check();
        assertThat(result.status()).isEqualTo(1);
        assertThat(result.output()).contains("This breaks the clients of v0.");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "feat!: drop the nickname",
            "feat(kid)!: drop the nickname",
            "feat(kid): drop the nickname\n\nBREAKING CHANGE: kids have no nickname",
            "feat(kid): change the kids (#7)\n\n* feat(kid)!: drop the nickname\n\n* test: cover it"
    })
    void aChangeThatSaysItBreaksClientsPasses(final String message) {
        this.oasdiffExitsWith(1);
        this.repository.git("commit", "--quiet", "--allow-empty", "--message", message);
        assertThat(this.check().status()).isZero();
    }

    @Test
    void whatAnEarlierChangeSaidDoesNotCount() {
        this.oasdiffExitsWith(1);
        this.repository.git("commit", "--quiet", "--allow-empty", "--message", "feat!: drop the nickname");
        this.repository.git("branch", "--force", "main");
        this.repository.commit(SPECIFICATION, specification("v0", "later"));
        assertThat(this.check().status()).isEqualTo(1);
    }

    @Test
    void aNewMajorVersionMayDiffer() {
        this.oasdiffExitsWith(1);
        this.repository.commit(SPECIFICATION, specification("v1", "after"));
        assertThat(this.check().status()).isZero();
    }

    @Test
    void aFailureOfTheToolIsNoBreakingChange() {
        this.oasdiffExitsWith(102);
        this.repository.git("commit", "--quiet", "--allow-empty", "--message", "feat!: drop the nickname");
        assertThat(this.check().status()).isEqualTo(102);
    }

    private void oasdiffExitsWith(final int status) {
        this.repository.commands().add("oasdiff", "exit " + status);
    }

    private TinyRepository.Result check() {
        return this.repository.run(List.of(SCRIPT.toString(), "main"));
    }

    private static String specification(final String version, final String title) {
        return "{\"info\": {\"version\": \"%s\", \"title\": \"%s\"}}\n".formatted(version, title);
    }

}
