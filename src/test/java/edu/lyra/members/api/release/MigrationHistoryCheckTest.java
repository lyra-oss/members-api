package edu.lyra.members.api.release;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * What the AWS build takes from {@code main} and the tags to check the database's history (migrations.buildspec.yml):
 * migrations, and nothing that the check would run.
 */
@Tag("infra")
class MigrationHistoryCheckTest {

    private static final String MIGRATIONS = "src/main/resources/db/migration/";

    @Test
    void takesTheMigrationsOfMainAndTheTagsButNoCallbackOrLink(@TempDir final Path directory) throws IOException {
        final TinyRepository repository = TinyRepository.in(Files.createDirectory(directory.resolve("repository")));
        repository.commit(MIGRATIONS + "V1__one.sql", "select 1;");
        repository.git("checkout", "--quiet", "-b", "tagged");
        repository.commit(MIGRATIONS + "V2__two.sql", "select 2;");
        repository.commit(MIGRATIONS + "beforeValidate.sql", "select 'run by the check';");
        Files.createSymbolicLink(repository.directory().resolve(MIGRATIONS + "V3__link.sql"), Path.of("/etc/hosts"));
        repository.git("add", MIGRATIONS);
        repository.git("commit", "--quiet", "--message", "a link");
        repository.git("tag", "v9.9.9");
        repository.git("checkout", "--quiet", "main");
        final Path history = directory.resolve("history");
        Files.createDirectories(history.resolve(MIGRATIONS));

        final TinyRepository.Result result = repository.run(List.of("bash", "-c", "set -euo pipefail\n" + theLoop()
                .replace("/tmp/repository", repository.directory().toString())
                .replace("/tmp/history", history.toString())));

        assertThat(result.status()).as(result.output()).isZero();
        assertThat(history.resolve(MIGRATIONS).toFile().list()).containsExactlyInAnyOrder("V1__one.sql", "V2__two.sql");
    }

    private static String theLoop() throws IOException {
        final String  buildspec = Files.readString(Path.of("infra/aws/modules/platform/migrations.buildspec.yml"));
        final Matcher loop      = Pattern.compile("(?ms)^ {8}tags=.*?^ {8}done$").matcher(buildspec);
        assertThat(loop.find()).as("the loop over main and the tags").isTrue();
        return loop.group().stripIndent();
    }

}
