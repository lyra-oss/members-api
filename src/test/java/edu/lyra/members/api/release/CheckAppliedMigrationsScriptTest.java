package edu.lyra.members.api.release;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

/** Which changes to migrations scripts/check-applied-migrations.sh refuses, against a base and against the releases. */
class CheckAppliedMigrationsScriptTest {

    private static final Path SCRIPT = Path.of("scripts", "check-applied-migrations.sh").toAbsolutePath();

    private static final String FIRST = "src/main/resources/db/migration/V1__first.sql";

    private TinyRepository repository;

    @BeforeEach
    void aReleasedMigration(@TempDir final Path directory) {
        this.repository = TinyRepository.in(directory);
        this.repository.commit(FIRST, "create table first();\n");
        this.repository.git("tag", "v0.1.0");
    }

    @Test
    void aNewMigrationPasses() {
        this.repository.commit("src/main/resources/db/migration/V2__second.sql", "create table second();\n");
        assertThat(this.check("HEAD~1").status()).isZero();
    }

    @Test
    void aChangeToAMigrationOfTheBaseFails() {
        this.repository.git("tag", "--delete", "v0.1.0");
        this.repository.commit(FIRST, "create table changed();\n");
        assertThat(this.check("HEAD~1").output()).contains(FIRST + " (M)");
    }

    @Test
    void aMigrationThatIsNotAsInAReleaseFailsEvenWhenTheBaseHasIt() {
        this.repository.commit(FIRST, "create table changed();\n");
        final TinyRepository.Result result = this.check("HEAD");
        assertThat(result.status()).isEqualTo(1);
        assertThat(result.output()).contains(FIRST + " (not as in v0.1.0)");
    }

    @Test
    void aReleaseWithAMigrationThatIsNotHerePasses() {
        this.repository.git("switch", "--quiet", "--create", "release");
        this.repository.commit("src/main/resources/db/migration/V2__fix.sql", "create table fix();\n");
        this.repository.git("tag", "v0.1.1");
        this.repository.git("switch", "--quiet", "main");
        assertThat(this.check("HEAD").status()).isZero();
    }

    @Test
    void aContentThatIsListedAsReplacedMayChangeOnce() {
        this.repository.git("tag", "--delete", "v0.1.0");
        this.repository.write("scripts/replaced-migrations.txt",
                              this.repository.git("rev-parse", "HEAD:" + FIRST) + " V1__first.sql\n");
        this.repository.commit(FIRST, "create table baseline();\n");
        assertThat(this.check("HEAD~1").status()).isZero();

        this.repository.commit(FIRST, "create table changed();\n");
        assertThat(this.check("HEAD~1").output()).contains(FIRST + " (M)");
    }

    // The baseline's V2 has the content of the listed V3: its name keeps it protected.
    @Test
    void aListedContentUnderAnotherNameStaysProtected() {
        this.repository.git("tag", "--delete", "v0.1.0");
        this.repository.write("scripts/replaced-migrations.txt",
                              this.repository.git("rev-parse", "HEAD:" + FIRST) + " V9__other.sql\n");
        this.repository.commit(FIRST, "create table changed();\n");

        assertThat(this.check("HEAD~1").output()).contains(FIRST + " (M)");
    }

    private TinyRepository.Result check(final String base) {
        return this.repository.run(List.of(SCRIPT.toString(), base));
    }

}
