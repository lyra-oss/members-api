package edu.lyra.members.api;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Tag;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Reads the files that hold the same fact in more than one place (the audience, the tenant, a version), so a test can
 * hold them to each other. Tests run from the root of the repository.
 *
 * <p>Tagged {@code infra}: CI runs these tests alone when a change touches nothing but Terraform (scripts/plan-ci.sh),
 * and the tag is inherited by every test that extends this class.
 */
@Tag("infra")
abstract class InfrastructureFixture {

    static String read(final String path) {
        try {
            return Files.readString(Path.of(path));
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * The first group of the first match of a pattern in a file.
     *
     * @param path  the file
     * @param regex the pattern, with one group around the value
     *
     * @return the value
     */
    static String valueIn(final String path, final String regex) {
        final Matcher matcher = Pattern.compile(regex).matcher(read(path));
        assertThat(matcher.find()).as("%s in %s", regex, path).isTrue();
        return matcher.group(1);
    }

}
