package edu.lyra.members.api.release;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;

/**
 * A version 0.1.0 with a candidate, on a main that has its migration and a release branch that moved on to 0.1.1, for
 * scripts/Retire.java.
 */
abstract class RetireScriptFixture {

    private static final Path SCRIPT = Path.of("scripts", "Retire.java").toAbsolutePath();

    static final String MIGRATION = "src/main/resources/db/migration/V1__a.sql";

    static final String POM = "<project><version>%s</version></project>\n";

    @TempDir
    private Path directory;

    @TempDir
    Path tools;

    TinyRepository repository;

    @BeforeEach
    void aReleasedVersion() {
        this.repository = TinyRepository.in(this.directory);
        this.repository.commit("pom.xml", POM.formatted("0.1.0-SNAPSHOT"));
        this.repository.commit(MIGRATION, "create table a (id int);\n");
        this.repository.git("tag", "v0.1.0-RC1");
        this.repository.git("tag", "v0.1.0");
        this.repository.git("tag", "v0.1.1-RC1");
        this.repository.git("update-ref", "refs/remotes/origin/main", "HEAD");
        this.repository.commit("pom.xml", POM.formatted("0.1.1-SNAPSHOT"));
        this.repository.git("update-ref", "refs/remotes/origin/release/v0.1.x", "HEAD");
    }

    TinyRepository.Result retire(final String... arguments) {
        final String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        return this.repository.runWithRecordedGh(
                Stream.concat(Stream.of(java, SCRIPT.toString()), Stream.of(arguments)).toList(), this.tools);
    }

    // What "gh" answers: a shell script that sees what it was asked in "$*".
    void answers(final String script) {
        this.tool("answers", script);
    }

    void tool(final String name, final String script) {
        try {
            final Path tool = Files.writeString(this.tools.resolve(name), "#!/bin/sh\n" + script);
            if(! tool.toFile().setExecutable(true)) {
                throw new IllegalStateException(name + " cannot be run");
            }
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // The deletions that "gh" was asked for, in order.
    List<String> deleted() {
        final Path calls = this.tools.resolve("calls");
        try {
            return Files.exists(calls)
                   ? Files.readAllLines(calls).stream()
                          .filter(call -> call.startsWith("api --method DELETE "))
                          .map(call -> call.substring("api --method DELETE ".length()))
                          .toList()
                   : List.of();
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

}
