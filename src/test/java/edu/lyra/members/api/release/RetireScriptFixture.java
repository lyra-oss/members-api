package edu.lyra.members.api.release;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;

/**
 * A version 0.1.0 with a candidate, on a main that has its migration and a release branch that moved on to 0.1.1, for
 * scripts/release/Retire.java.
 */
abstract class RetireScriptFixture {

    static final String MIGRATION = "src/main/resources/db/migration/V1__a.sql";

    private static final String DELETION = "gh api --method DELETE ";

    TinyRepository repository;

    @BeforeEach
    void aReleasedVersion(@TempDir final Path directory) {
        this.repository = TinyRepository.in(directory);
        this.repository.commit("pom.xml", TinyRepository.pom("0.1.0-SNAPSHOT"));
        this.repository.commit(MIGRATION, "create table a (id int);\n");
        this.repository.git("tag", "v0.1.0-RC1");
        this.repository.git("tag", "v0.1.0");
        this.repository.git("tag", "v0.1.1-RC1");
        this.repository.git("update-ref", "refs/remotes/origin/main", "HEAD");
        this.repository.commit("pom.xml", TinyRepository.pom("0.1.1-SNAPSHOT"));
        this.repository.git("update-ref", "refs/remotes/origin/release/v0.1.x", "HEAD");
    }

    TinyRepository.Result retire(final String step, final String version) {
        return this.repository.script("Retire", step, version);
    }

    // The deletions that "gh" was asked for, in order.
    List<String> deleted() {
        return this.repository.commands().calls().stream()
                              .filter(call -> call.startsWith(DELETION))
                              .map(call -> call.substring(DELETION.length()))
                              .toList();
    }

}
