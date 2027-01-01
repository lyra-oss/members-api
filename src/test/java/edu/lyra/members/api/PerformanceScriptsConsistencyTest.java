package edu.lyra.members.api;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The performance scripts, written by hand, keep up with the API: each list endpoint is read by a script or states here
 * why not, and the API has each path that a script reads. Only read endpoints are in scope.
 */
class PerformanceScriptsConsistencyTest
        extends InfrastructureFixture {

    private static final String SPECIFICATION = "postman/specs/Lyra Members API/index.json";

    private static final Path SCRIPTS = Path.of("src", "test", "k6");

    // A call of get() in a script: its second argument, a literal, up to a query.
    private static final Pattern CALL = Pattern.compile("\\bget\\(\\s*\"[^\"]*\",\\s*[\"`](/[^\"`?]*)");

    private static final Pattern COMMENT = Pattern.compile("(?s)/\\*.*?\\*/|(?<![:\"])//[^\\n]*");

    private static final String NEEDS_AN_ID = "It needs the id of a record, which no script has: docs/testing.md";

    private static final Map<String, String> NOT_MEASURED = Map.of(
            "/adults", "The scripts kept the reads they had when this rule came: docs/testing.md",
            "/parents/{}/kids", NEEDS_AN_ID,
            "/schools/{}/classrooms", NEEDS_AN_ID,
            "/schools/{}/classrooms/{}/kids", NEEDS_AN_ID,
            "/schools/{}/teachers", NEEDS_AN_ID,
            "/classrooms/{}/teachers", NEEDS_AN_ID);

    private final JsonNode paths = JsonMapper.shared().readTree(read(SPECIFICATION)).path("paths");

    @Test
    void everyListIsReadByAScriptOrStatesWhyNot() {
        final Set<String> lists = this.endpoints(get -> get.toString().contains("/schemas/PagedModel"));
        final Set<String> unread = lists.stream().filter(list -> ! called().contains(list)).collect(Collectors.toSet());

        // Both ways: a reason of a list that a script reads, or that is gone, is out of date.
        assertThat(lists).isNotEmpty();
        assertThat(unread).containsExactlyInAnyOrderElementsOf(NOT_MEASURED.keySet());
    }

    @Test
    void theScriptsReadOnlyWhatTheApiHas() {
        assertThat(called()).isNotEmpty().isSubsetOf(this.endpoints(get -> true));
    }

    /** The paths of the GET operations that pass the filter, without the names of their parameters. */
    private Set<String> endpoints(final Predicate<JsonNode> filter) {
        return this.paths.properties().stream()
                .filter(path -> path.getValue().has("get") && filter.test(path.getValue().path("get")))
                .map(path -> withoutNames(path.getKey())).collect(Collectors.toSet());
    }

    private static Set<String> called() {
        try(Stream<Path> files = Files.list(SCRIPTS)) {
            return files.filter(file -> file.toString().endsWith(".ts"))
                        .map(file -> COMMENT.matcher(read(file.toString())).replaceAll(""))
                        .flatMap(script -> CALL.matcher(script).results())
                        .map(call -> withoutNames(call.group(1))).collect(Collectors.toSet());
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // "{schoolId}" in the specification and "${school}" in a script are both "{}".
    private static String withoutNames(final String path) {
        return path.replaceAll("\\$?\\{[^}]*}", "{}");
    }

}
