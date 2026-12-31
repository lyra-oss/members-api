package edu.lyra.members.api;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

// Git converts line endings as .gitattributes says, but only in what is committed with it: Dependabot writes files
// through GitHub's API, and stored mvnw.cmd with Windows ones, which every checkout then showed as changed.
@Tag("infra")
class LineEndingsTest {

    @Test
    void storesEveryTextFileWithUnixLineEndings() throws IOException, InterruptedException {
        final Process      git = new ProcessBuilder("git", "ls-files", "--eol").redirectErrorStream(true).start();
        final List<String> files;
        try (BufferedReader output = git.inputReader(StandardCharsets.UTF_8)) {
            files = output.lines().toList();
        }

        assertThat(git.waitFor()).isZero();
        assertThat(files)
                .isNotEmpty()
                .filteredOn(file -> file.startsWith("i/crlf") || file.startsWith("i/mixed"))
                .as("Files stored with Windows line endings: run \"git add --renormalize .\" and commit")
                .isEmpty();
    }
}
