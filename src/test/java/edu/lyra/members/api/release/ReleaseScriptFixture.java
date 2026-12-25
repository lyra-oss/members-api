package edu.lyra.members.api.release;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;

/** A release branch at 0.1.0-SNAPSHOT in a repository of its own, to run scripts/Release.java on. */
abstract class ReleaseScriptFixture {

    private static final Path SCRIPT = Path.of("scripts", "Release.java").toAbsolutePath();

    @TempDir
    private Path directory;

    TinyRepository repository;

    @BeforeEach
    void aReleaseBranch() {
        this.repository = TinyRepository.in(this.directory);
        this.repository.commit("pom.xml", pom("0.1.0-SNAPSHOT"));
    }

    // As "mvnw release:prepare" leaves it: the tag one commit ahead of the branch, which stays where it was.
    void tagBesideTheBranch(final String tag) {
        this.repository.git("commit", "--quiet", "--allow-empty", "--message", "release " + tag);
        this.repository.git("tag", tag);
        this.repository.git("reset", "--quiet", "--hard", "HEAD~1");
    }

    static String pom(final String version) {
        return "<project><version>" + version + "</version></project>\n";
    }

    TinyRepository.Result release(final String stage) {
        final String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        return this.repository.run(List.of(java, SCRIPT.toString(), stage));
    }

}
