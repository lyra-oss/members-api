package edu.lyra.members.api.release;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** A repository of a few files, for the tests of the scripts that check one. Nothing outside it is read or changed. */
record TinyRepository(Path directory) {

    record Result(int status, String output) {}

    static TinyRepository in(final Path directory) {
        final TinyRepository repository = new TinyRepository(directory);
        repository.git("init", "--quiet", "--initial-branch=main");
        repository.git("config", "user.name", "Test");
        repository.git("config", "user.email", "test@example.invalid");
        repository.git("config", "commit.gpgsign", "false");
        repository.git("config", "tag.gpgsign", "false");
        return repository;
    }

    void commit(final String file, final String content) {
        try {
            Files.createDirectories(this.directory.resolve(file).getParent());
            Files.writeString(this.directory.resolve(file), content);
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
        this.git("add", file);
        this.git("commit", "--quiet", "--message", "change " + file);
    }

    void git(final String... arguments) {
        final Result result = this.run(Stream.concat(Stream.of("git"), Stream.of(arguments)).toList());
        assertThat(result.status()).as("git %s: %s", String.join(" ", arguments), result.output()).isZero();
    }

    Result run(final List<String> command) {
        return this.run(command, environment -> {});
    }

    // With a "gh" that writes down what it is asked and the files it is sent, in "calls" beside it, and answers what
    // a shell script "answers" beside it says, if there is one. GITHUB_REPOSITORY is acme/api.
    Result runWithRecordedGh(final List<String> command, final Path tools) {
        try {
            final Path gh = Files.writeString(tools.resolve("gh"), """
                    #!/bin/sh
                    calls="$(dirname "$0")/calls"
                    echo "$@" >> "$calls"
                    for field in "$@"; do
                        case "$field" in
                            content=@*) cat "${field#content=@}" >> "$calls"; echo >> "$calls" ;;
                        esac
                    done
                    answers="$(dirname "$0")/answers"
                    if [ -f "$answers" ]; then . "$answers"; fi
                    """);
            assertThat(gh.toFile().setExecutable(true)).isTrue();
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
        return this.run(command, environment -> {
            environment.put("GITHUB_REPOSITORY", "acme/api");
            environment.merge("PATH", tools.toString(), (old, ahead) -> ahead + File.pathSeparator + old);
        });
    }

    Result run(final List<String> command, final Consumer<Map<String, String>> variables) {
        final ProcessBuilder builder = new ProcessBuilder(command).directory(this.directory.toFile())
                                                                  .redirectErrorStream(true);
        // A JVM announces the options it takes from these, which would be part of the output.
        builder.environment().keySet().removeAll(List.of("JAVA_TOOL_OPTIONS", "_JAVA_OPTIONS"));
        variables.accept(builder.environment());
        try {
            final Process process = builder.start();
            final String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            return new Result(process.waitFor(), output);
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        } catch(final InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

}
