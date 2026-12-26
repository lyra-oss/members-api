package edu.lyra.members.api.release;

import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;

/** A release branch at 0.1.0-SNAPSHOT in a repository of its own, to run scripts/release/Release.java on. */
abstract class ReleaseScriptFixture {

    TinyRepository repository;

    @BeforeEach
    void aReleaseBranch(@TempDir final Path directory) {
        this.repository = TinyRepository.in(directory);
        this.repository.commit("pom.xml", TinyRepository.pom("0.1.0-SNAPSHOT"));
    }

    // As "mvnw release:prepare" leaves it: the tag one commit ahead of the branch, which stays where it was.
    void tagBesideTheBranch(final String tag) {
        this.repository.git("commit", "--quiet", "--allow-empty", "--message", "release " + tag);
        this.repository.git("tag", tag);
        this.repository.git("reset", "--quiet", "--hard", "HEAD~1");
    }

    TinyRepository.Result release(final String stage) {
        return this.repository.script("Release", stage);
    }

}
