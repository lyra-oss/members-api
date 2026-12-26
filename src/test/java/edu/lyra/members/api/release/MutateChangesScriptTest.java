package edu.lyra.members.api.release;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

/** Which classes scripts/mutate-changes.sh gives to the mutation tests. A fake Maven prints how it is called. */
class MutateChangesScriptTest {

    private static final Path SCRIPT = Path.of("scripts", "mutate-changes.sh").toAbsolutePath();

    private static final String KID = "src/main/java/acme/Kid.java";
    private static final String KID_TEST = "src/test/java/acme/KidTest.java";

    private TinyRepository repository;

    @BeforeEach
    void aClassWithItsTest(@TempDir final Path directory) {
        this.repository = TinyRepository.in(directory);
        this.repository.commit("mvnw", "#!/bin/sh\necho \"$@\"\n");
        this.repository.commit(KID, "class Kid {}\n");
        this.repository.commit(KID_TEST, "class KidTest {}\n");
        assertThat(this.repository.directory().resolve("mvnw").toFile().setExecutable(true)).isTrue();
        this.repository.git("switch", "--quiet", "--create", "change");
    }

    @Test
    void aChangedClassIsMutatedWithTheOnesInsideIt() {
        this.repository.commit(KID, "class Kid { }\n");
        assertThat(this.mutated()).contains("-Dmutation.classes=acme.Kid,acme.Kid$*\n");
    }

    @Test
    void aChangedTestMutatesItsClassEvenBeforeACommit() {
        this.repository.write(KID_TEST, "class KidTest { }\n");
        assertThat(this.mutated()).contains("-Dmutation.classes=acme.Kid,acme.Kid$*\n");
    }

    @Test
    void aClassIsNamedOnceThoughItsTestChangedToo() {
        this.repository.commit(KID, "class Kid { }\n");
        this.repository.commit(KID_TEST, "class KidTest { }\n");
        assertThat(this.mutated()).containsOnlyOnce("acme.Kid,");
    }

    @Test
    void aNewClassCountsBeforeACommit() {
        this.repository.write("src/main/java/acme/School.java", "class School {}\n");
        assertThat(this.mutated()).contains("-Dmutation.classes=acme.School,acme.School$*\n");
    }

    @Test
    void aClassWithNothingToMutateDoesNotFail() {
        this.repository.commit(KID, "interface Kid {}\n");
        assertThat(this.mutated()).contains("-DfailWhenNoMutations=false");
    }

    @Test
    void whatIsNoClassOfTheApplicationMutatesNothing() {
        this.repository.git("rm", "--quiet", KID);
        this.repository.git("commit", "--quiet", "--message", "remove the class");
        this.repository.commit("src/test/java/acme/RulesTest.java", "class RulesTest {}\n");
        assertThat(this.mutated()).startsWith("No class changed since");
    }

    private String mutated() {
        final TinyRepository.Result result = this.repository.run(List.of(SCRIPT.toString(), "main"));
        assertThat(result.status()).as(result.output()).isZero();
        return result.output();
    }

}
