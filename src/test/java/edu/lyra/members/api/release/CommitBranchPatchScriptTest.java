package edu.lyra.members.api.release;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

/** What scripts/commit-branch-patch.sh lets a repair of dependabot-fix.yml change on a branch. */
class CommitBranchPatchScriptTest {

    private static final Path   SCRIPT    = Path.of("scripts", "commit-branch-patch.sh").toAbsolutePath();
    private static final String MIGRATION = "src/main/resources/db/migration/V20270101000000__";

    private Path           patch;
    private TinyRepository repository;
    private String         tip;

    @BeforeEach
    void aBranch(@TempDir final Path directory) {
        this.patch = directory.resolve("a.patch");
        this.repository = TinyRepository.in(directory);
        this.repository.commit("pom.xml", "one\n");
        this.repository.commit(MIGRATION + "one.sql", "one\n");
        this.tip = this.repository.git("rev-parse", "HEAD");
    }

    @ParameterizedTest
    @CsvSource({
            "fix, pom.xml, fix: adapt the code to the new versions of the dependencies",
            "fix, src/main/java/A.java, fix: adapt the code to the new versions of the dependencies",
            "migration, src/main/resources/db/migration/V20270102000000__two.sql, "
            + "feat(db): write the migration for the entity changes",
            "artifacts, postman/specs/Lyra Members API/index.json, chore: regenerate API artifacts",
            "artifacts, security/permissions.json, chore: regenerate API artifacts" })
    void aPatchWithinThePathsOfItsRepairIsCommitted(final String kind, final String file, final String message)
            throws IOException {
        this.repository.write(file, "two\n");

        assertThat(this.commit(kind).status()).isZero();
        assertThat(this.repository.git("log", "--format=%s", this.tip + "..")).isEqualTo(message);
        assertThat(this.repository.git("show", "HEAD:" + file)).isEqualTo("two");
    }

    @ParameterizedTest
    @CsvSource({
            "fix, .github/workflows/ci.yml", "fix, .github/actions/a/action.yml", "fix, scripts/a.sh", "fix, mvnw",
            "fix, .mvn/extensions.xml", "fix, pom.xml.bak", "fix, src/mainly/A.java", "fix, src/main/a\"b.java",
            "migration, pom.xml", "migration, src/main/resources/db/migration/V1__two.sql",
            "artifacts, .github/workflows/ci.yml", "artifacts, src/test/k6/smoke.ts" })
    void aPatchWithAnyOtherFileIsRefusedWhole(final String kind, final String file)
            throws IOException {
        this.repository.write("src/main/java/A.java", "allowed in a fix\n");
        this.repository.write(file, "two\n");

        this.isRefused(kind);
    }

    // The migrations of main are beside the script.
    @Test
    void aMigrationOfMainIsNotChanged()
            throws IOException {
        this.repository.write("src/main/resources/db/migration/V1__create_schema.sql", "two\n");

        this.isRefused("migration");
    }

    @Test
    void aMigrationThatOnlyTheBranchHasCanBeCorrected()
            throws IOException {
        this.repository.write(MIGRATION + "one.sql", "two\n");

        assertThat(this.commit("migration").status()).isZero();
        assertThat(this.repository.git("show", "HEAD:" + MIGRATION + "one.sql")).isEqualTo("two");
    }

    @Test
    void aMigrationThatExistsIsNotDeleted()
            throws IOException {
        Files.delete(this.repository.directory().resolve(MIGRATION + "one.sql"));

        this.isRefused("migration");
    }

    // Moved into an allowed directory, a file also leaves the one it was in.
    @Test
    void aFileIsNotMovedFromElsewhere()
            throws IOException {
        this.repository.commit("scripts/a.sh", "a script\n");
        this.tip = this.repository.git("rev-parse", "HEAD");
        this.repository.write("src/main/a.sh", "a script\n");
        Files.delete(this.repository.directory().resolve("scripts/a.sh"));

        this.isRefused("fix");
    }

    @Test
    void aLinkOrAnExecutableIsRefused()
            throws IOException {
        final Path file = this.repository.directory().resolve("src/main/a");
        Files.createSymbolicLink(file, Path.of("../../.github"));
        this.isRefused("fix");

        Files.writeString(file, "a script\n");
        assertThat(file.toFile().setExecutable(true)).isTrue();
        this.isRefused("fix");
    }

    @Test
    void aKindThatThereIsNotIsRefused()
            throws IOException {
        this.repository.write("pom.xml", "two\n");

        assertThat(this.commit("anything").status()).isEqualTo(2);
    }

    private void isRefused(final String kind)
            throws IOException {
        final TinyRepository.Result result = this.commit(kind);

        assertThat(result.status()).isEqualTo(1);
        assertThat(result.output()).contains("nothing is committed");
        assertThat(this.repository.git("rev-parse", "HEAD")).isEqualTo(this.tip);
        assertThat(this.repository.git("diff", "--cached")).as("what the next commit would take").isEmpty();
    }

    /** Takes what changed as a patch, as the workflow does, and applies it to the branch as it was. */
    private TinyRepository.Result commit(final String kind)
            throws IOException {
        this.repository.git("add", "--all");
        Files.writeString(this.patch, this.repository.git("diff", "--cached", "--binary") + "\n");
        this.repository.git("reset", "--quiet", "--hard");
        return this.repository.run(List.of(SCRIPT.toString(), ".", kind, this.patch.toString()));
    }

}
