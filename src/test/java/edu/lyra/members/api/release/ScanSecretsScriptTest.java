package edu.lyra.members.api.release;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

/** When scripts/scan-secrets.sh fails. A fake docker answers as gitleaks does. */
class ScanSecretsScriptTest {

    private static final Path SCRIPT = Path.of("scripts", "scan-secrets.sh").toAbsolutePath();

    private TinyRepository repository;

    @BeforeEach
    void aRepository(@TempDir final Path directory) {
        this.repository = TinyRepository.in(directory);
        this.repository.commit("README.md", "Text\n");
    }

    @Test
    void whatHoldsNoSecretPasses() {
        this.repository.commands().add("docker", "echo '8:00AM INF no leaks found'");
        assertThat(this.scan().status()).isZero();
    }

    @Test
    void aSecretFails() {
        this.repository.commands().add("docker", "echo '8:00AM WRN leaks found: 1'; exit 1");
        assertThat(this.scan().status()).isEqualTo(1);
    }

    // As gitleaks does when git cannot read the history.
    @Test
    void aScanThatReadNothingFailsAlthoughGitleaksSucceeds() {
        this.repository.commands().add("docker", "echo '8:00AM ERR error=\"stderr is not empty\"' >&2");
        final TinyRepository.Result result = this.scan();
        assertThat(result.status()).isEqualTo(1);
        assertThat(result.output()).contains("stderr is not empty");
    }

    private TinyRepository.Result scan() {
        return this.repository.run(List.of(SCRIPT.toString()));
    }

}
