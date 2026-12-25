package edu.lyra.members.api.release;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

/** Which migrations of earlier releases scripts/CheckReleaseMigrations.java requires of a commit to release. */
class CheckReleaseMigrationsScriptTest {

    private static final Path SCRIPT = Path.of("scripts", "CheckReleaseMigrations.java").toAbsolutePath();

    private static final String FOLDER = "src/main/resources/db/migration/";

    private static final String FIX = FOLDER + "V2__fix.sql";

    @TempDir
    private Path directory;

    private TinyRepository repository;

    // main is at 0.2.0, after the release of 0.1.0.
    @BeforeEach
    void aReleaseAndTheNextVersion() {
        this.repository = TinyRepository.in(this.directory);
        this.repository.commit(FOLDER + "V1__first.sql", "create table first();\n");
        this.repository.git("tag", "v0.1.0");
        this.repository.commit("pom.xml", ReleaseScriptFixture.pom("0.2.0-SNAPSHOT"));
    }

    @Test
    void aFixOfAnEarlierLineMustBeBroughtFirst() {
        this.releaseBeside("v0.1.1", FIX);

        final TinyRepository.Result result = this.check();
        assertThat(result.status()).as(result.output()).isEqualTo(1);
        assertThat(result.output()).contains(FIX + " (as in v0.1.1)");

        this.repository.commit(FIX, "create table v0_1_1();\n");
        assertThat(this.check().status()).isZero();
    }

    @Test
    void aBroughtMigrationMustBeUnchanged() {
        this.releaseBeside("v0.1.1", FIX);
        this.repository.commit(FIX, "create table another();\n");

        assertThat(this.check().output()).contains(FIX + " (as in v0.1.1)");
    }

    @Test
    void theCandidatesOfTheVersionItselfCountToo() {
        this.releaseBeside("v0.2.0-RC1", FIX);

        assertThat(this.check().output()).contains(FIX + " (as in v0.2.0-RC1)");
    }

    @Test
    void aNewerLineAndATagThatIsNoReleaseDoNotCount() {
        this.releaseBeside("v0.2.1-RC1", FIX);
        this.releaseBeside("v1.0.0", FOLDER + "V3__newer.sql");
        this.releaseBeside("vendor", FOLDER + "V4__other.sql");

        final TinyRepository.Result result = this.check();
        assertThat(result.status()).as(result.output()).isZero();
    }

    @Test
    void onlyACommitThatIsToBeReleasedIsChecked() {
        this.repository.commit("pom.xml", ReleaseScriptFixture.pom("0.2.0"));

        assertThat(this.check().output()).contains("not at the X.Y.Z-SNAPSHOT");
    }

    private void releaseBeside(final String tag, final String migration) {
        this.repository.git("switch", "--quiet", "--create", "line-" + tag);
        this.repository.commit(migration, "create table " + tag.replaceAll("\\W", "_") + "();\n");
        this.repository.git("tag", tag);
        this.repository.git("switch", "--quiet", "main");
    }

    private TinyRepository.Result check() {
        final String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        return this.repository.run(List.of(java, SCRIPT.toString()));
    }

}
