package edu.lyra.members.api.release;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A repository of a few files, for the tests of the scripts that check one. Nothing outside it is read or changed: what
 * the scripts ask of GitHub goes to a fake {@code gh}, for the repository {@code acme/api}.
 *
 * @param directory where its files are
 * @param commands  what stands in for the commands that reach other services
 */
record TinyRepository(
        Path directory,
        FakeCommands commands
) {

    record Result(int status, String output) {}

    /** Makes one in an empty directory. */
    static TinyRepository in(final Path directory) {
        final TinyRepository repository;
        try {
            repository = new TinyRepository(Files.createDirectory(directory.resolve("repository")),
                                            new FakeCommands(Files.createDirectory(directory.resolve("commands"))));
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
        repository.commands.add("gh", "");
        repository.git("init", "--quiet", "--initial-branch=main");
        repository.git("config", "user.name", "Test");
        repository.git("config", "user.email", "test@example.invalid");
        repository.git("config", "commit.gpgsign", "false");
        repository.git("config", "tag.gpgsign", "false");
        return repository;
    }

    /** The least that a script reads of a pom. */
    static String pom(final String version) {
        return "<project><version>" + version + "</version></project>\n";
    }

    void write(final String file, final String content) {
        try {
            Files.createDirectories(this.directory.resolve(file).getParent());
            Files.writeString(this.directory.resolve(file), content);
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    void commit(final String file, final String content) {
        this.write(file, content);
        this.git("add", file);
        this.git("commit", "--quiet", "--message", "change " + file);
    }

    /** Runs git, which must succeed, and gives what it prints. */
    String git(final String... arguments) {
        final Result result = this.run(Stream.concat(Stream.of("git"), Stream.of(arguments)).toList());
        assertThat(result.status()).as("git %s: %s", String.join(" ", arguments), result.output()).isZero();
        return result.output().strip();
    }

    /** Runs a script of the folder {@code scripts/release}, by the name of its class. */
    Result script(final String name, final String... arguments) {
        return this.run(Scripts.command(name, arguments));
    }

    Result run(final List<String> command) {
        final ProcessBuilder builder = new ProcessBuilder(command).directory(this.directory.toFile())
                                                                  .redirectErrorStream(true);
        // A JVM announces the options it takes from these, which would be part of the output.
        builder.environment().keySet().removeAll(List.of("JAVA_TOOL_OPTIONS", "_JAVA_OPTIONS"));
        builder.environment().put("GITHUB_REPOSITORY", "acme/api");
        this.commands.putAheadOfTheRealOnes(builder.environment());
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
