package edu.lyra.members.api.release;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;

/**
 * A release line 0.1 that moved on to 0.1.1, and a main that moved on to 0.2.0, for scripts/CopyFix.java. The pushes
 * are commits on the release branch.
 */
abstract class CopyFixScriptFixture {

    private static final Path SCRIPT = Path.of("scripts", "CopyFix.java").toAbsolutePath();

    static final String POM = """
            <project>
              <version>%s</version>
              <name>members</name>
              <packaging>jar</packaging>
              <description>%s</description>
              <scm>
                <tag>HEAD</tag>
              </scm>
            </project>
            """;

    @TempDir
    private Path directory;

    @TempDir
    private Path tools;

    TinyRepository repository;

    @BeforeEach
    void aReleaseLineAndAMainThatMovedOn() {
        this.repository = TinyRepository.in(this.directory);
        this.repository.commit("pom.xml", POM.formatted("0.1.0-SNAPSHOT", "Members"));
        this.repository.commit("src/Fix.java", "class Fix {}\n");
        this.repository.git("branch", "release/v0.1.x");
        this.repository.commit("pom.xml", POM.formatted("0.2.0-SNAPSHOT", "Members"));
        this.repository.git("update-ref", "refs/remotes/origin/main", "main");
        this.repository.git("checkout", "--quiet", "release/v0.1.x");
        this.repository.commit("pom.xml", POM.formatted("0.1.1-SNAPSHOT", "Members"));
        this.repository.git("tag", "v0.1.0");
    }

    // Another release line, at what main holds now.
    void line(final String name) {
        this.repository.git("update-ref", "refs/remotes/origin/release/" + name, "origin/main");
    }

    String head() {
        return this.repository.run(List.of("git", "rev-parse", "HEAD")).output().strip();
    }

    TinyRepository.Result copySince(final String before) {
        final String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        return this.repository.runWithRecordedGh(
                List.of(java, SCRIPT.toString(), "release/v0.1.x", before, this.head()), this.tools);
    }

    // What "gh" was asked, one line each but for the lines of a body.
    List<String> calls() {
        final Path calls = this.tools.resolve("calls");
        try {
            return Files.exists(calls) ? Files.readAllLines(calls) : List.of();
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    List<String> pullRequests() {
        return this.calls().stream().filter(call -> call.startsWith("api repos/acme/api/pulls ")).toList();
    }

}
