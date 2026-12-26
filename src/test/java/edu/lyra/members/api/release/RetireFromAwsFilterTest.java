package edu.lyra.members.api.release;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

/** What the retirement of a version takes out of an environment and out of ECR (the filters of its two actions). */
class RetireFromAwsFilterTest {

    private static final Path ACTIONS = Path.of(".github", "actions").toAbsolutePath();

    private static final String RELEASES = """
            [{"release":"0.1.0","commit":"aaa"},{"release":"0.1.0-RC1","commit":"bbb"}]""";

    @TempDir
    private Path directory;

    @Test
    void onlyTheLiveVersionsThatRunARetiredReleaseGo() {
        final String running = """
                {"v0":{"release":"0.1.0-RC1","commit":"bbb"},"v1":{"release":"1.0.0","commit":"ccc"}}""";

        assertThat(this.jq("retire-from-aws/keep.jq", "releases", RELEASES, running))
                .isEqualTo("{\"v1\":{\"release\":\"1.0.0\",\"commit\":\"ccc\"}}");
        // A release that only starts like a retired one stays.
        final String later = """
                {"v0":{"release":"0.1.0-RC10","commit":"ddd"}}""";
        assertThat(this.jq("retire-from-aws/keep.jq", "releases", RELEASES, later)).isEqualTo(later);
        assertThat(this.jq("retire-from-aws/keep.jq", "releases", RELEASES, "{}")).isEqualTo("{}");
    }

    @Test
    void onlyTheImagesThatEcrHasAreDeleted() {
        assertThat(this.jq("delete-from-ecr/images.jq", "present", "[\"sha-bbb\",\"sha-ccc\"]", RELEASES))
                .isEqualTo("[{\"imageTag\":\"sha-bbb\"}]");
        assertThat(this.jq("delete-from-ecr/images.jq", "present", "[]", RELEASES)).isEqualTo("[]");
    }

    private String jq(final String filter, final String name, final String value, final String input) {
        final TinyRepository scratch = new TinyRepository(this.directory, new FakeCommands(this.directory));
        final TinyRepository.Result result = scratch.run(List.of(
                "bash", "-c", "jq -c --argjson \"$1\" \"$2\" -f \"$3\" <<< \"$4\"", "jq",
                name, value, ACTIONS.resolve(filter).toString(), input));
        assertThat(result.status()).as(result.output()).isZero();
        return result.output().strip();
    }

}
