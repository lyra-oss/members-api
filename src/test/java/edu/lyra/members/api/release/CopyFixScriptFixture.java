package edu.lyra.members.api.release;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;

/**
 * A release line 0.1 that moved on to 0.1.1, and a main that moved on to 0.2.0, for scripts/release/CopyFix.java. The
 * pushes are commits on the release branch.
 */
abstract class CopyFixScriptFixture {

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

    TinyRepository repository;

    @BeforeEach
    void aReleaseLineAndAMainThatMovedOn(@TempDir final Path directory) {
        this.repository = TinyRepository.in(directory);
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
        return this.repository.git("rev-parse", "HEAD");
    }

    TinyRepository.Result copySince(final String before) {
        return this.repository.script("CopyFix", "release/v0.1.x", before, this.head());
    }

    List<String> calls() {
        return this.repository.commands().calls();
    }

    // Those that it asks a workflow of main for.
    List<String> pullRequests() {
        return this.calls().stream().filter(call -> call.startsWith(
                "gh api repos/acme/api/actions/workflows/open-pull-request.yml/dispatches -f ref=main ")).toList();
    }

}
