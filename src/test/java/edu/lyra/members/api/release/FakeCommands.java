package edu.lyra.members.api.release;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Commands that a script finds in place of the real ones. Each writes down how it is called, and what is in the files
 * that it is given as {@code field=@file}, before it does what the test says.
 */
record FakeCommands(Path directory) {

    private static final String RECORD = """
            #!/bin/sh
            calls="$(dirname "$0")/calls"
            echo "$(basename "$0") $*" >> "$calls"
            for field in "$@"; do
                case "$field" in
                    *=@*) cat "${field#*=@}" >> "$calls"; echo >> "$calls" ;;
                esac
            done
            """;

    /**
     * Makes a command, or changes what it does.
     *
     * @param name   the command
     * @param script what it does, as a shell script that sees how it was called in {@code $*}
     */
    void add(final String name, final String script) {
        this.write(name, RECORD + script);
        assertThat(this.directory.resolve(name).toFile().setExecutable(true)).isTrue();
    }

    /** Writes a file that they read, beside them. */
    void write(final String name, final String content) {
        try {
            Files.writeString(this.directory.resolve(name), content);
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** What was called, in order: a line for each call, and those of the files that it was given. */
    List<String> calls() {
        final Path calls = this.directory.resolve("calls");
        try {
            return Files.exists(calls) ? Files.readAllLines(calls) : List.of();
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    void putAheadOfTheRealOnes(final Map<String, String> environment) {
        environment.merge("PATH", this.directory.toString(), (real, fake) -> fake + File.pathSeparator + real);
    }

}
