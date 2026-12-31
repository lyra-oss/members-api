package edu.lyra.members.api.release;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

class CheckLineEndingsScriptTest {

    private static final Path SCRIPT = Path.of("scripts", "check-line-endings.sh").toAbsolutePath();

    private TinyRepository repository;

    @BeforeEach
    void aRepositoryThatConvertsNothing(@TempDir final Path directory) {
        this.repository = TinyRepository.in(directory);
        this.repository.git("config", "core.autocrlf", "false");
        this.repository.commit("unix.txt", "one\ntwo\n");
    }

    @Test
    void unixLineEndingsPass() {
        assertThat(this.check().status()).isZero();
    }

    @Test
    void aFileWithWindowsLineEndingsFailsAndIsNamed() {
        this.repository.commit("mvnw.cmd", "one\r\ntwo\r\n");

        final TinyRepository.Result result = this.check();
        assertThat(result.status()).isEqualTo(1);
        assertThat(result.output()).contains("mvnw.cmd", "git add --renormalize .").doesNotContain("unix.txt");
    }

    @Test
    void aFileWithBothKindsOfLineEndingsFails() {
        this.repository.commit("mixed.txt", "one\r\ntwo\n");

        assertThat(this.check().output()).contains("mixed.txt");
    }

    private TinyRepository.Result check() {
        return this.repository.run(List.of(SCRIPT.toString()));
    }

}
