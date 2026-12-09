package edu.lyra.members.api.architecture;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Rules about what ArchUnit cannot see in bytecode: comments, local names and scripts.
 *
 * @author Esteban Cristóbal Rodríguez
 */
class SourceRulesTest {

    private static final List<String> MODULES = List.of("adult", "school", "kid");

    private static final Path MAIN = Path.of("src/main/java/edu/lyra/members/api");

    private static final Path TEST = Path.of("src/test/java/edu/lyra/members/api");

    private static final Pattern COMMENT = Pattern.compile("(?s)/\\*.*?\\*/|(?<![:\"])//[^\\n]*");

    // Names that are plain words of the business, such as School, are deliberately not matched.
    private static final List<String> TECHNICAL_SUFFIXES = List.of(
            "Repository", "Service", "Policy", "Adapter", "Mapper", "Controller", "Configuration", "Guard", "Model",
            "View", "Command", "Request", "Exception");

    private static final Pattern VIEW_CALLED_MODEL = Pattern.compile("View\\s+model\\b");

    private static final Pattern METHOD_NAME = Pattern.compile("void (\\w+)\\(");

    private static final Pattern STATUS_ONLY_STEP = Pattern.compile(
            "@(Then|And)\\(.*\\)\\s+public void \\w+\\(\\)\\s+throws Exception \\{\\s+" +
            "this\\.scenarioContext\\.getResultActions\\(\\)\\.andExpect\\(status\\(\\)\\.\\w+\\(\\)\\);\\s+}");

    private static boolean isTechnical(final String name) {
        return TECHNICAL_SUFFIXES.stream().anyMatch(suffix -> name.length() > suffix.length() && name.endsWith(suffix));
    }

    @Test
    void commentsDoNotNameTheInternalsOfAnotherModule() {
        // Another module's internals change without notice, and after a split they are not even there to look up.
        final Map<String, String> owners = MODULES.stream().flatMap(
                module -> javaFiles(MAIN.resolve(module))
                        .filter(file -> ! file.getParent().endsWith(module))
                        .map(file -> Map.entry(simpleName(file), module)))
                .filter(entry -> isTechnical(entry.getKey()))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));

        final Stream<String> offences = javaFiles(MAIN).flatMap(file -> {
            final String comments = COMMENT.matcher(read(file)).results().map(MatchResult::group)
                                           .collect(Collectors.joining(" "));
            return owners.entrySet().stream()
                         .filter(owner -> ! file.startsWith(MAIN.resolve(owner.getValue())))
                         .filter(owner -> Pattern.compile("\\b" + owner.getKey() + "\\b").matcher(comments).find())
                         .map(owner -> "%s names %s".formatted(file, owner.getKey()));
        });

        assertThat(owners).isNotEmpty();
        assertThat(offences).isEmpty();
    }

    private static Stream<Path> javaFiles(final Path root) {
        return filesUnder(root).filter(file -> file.toString().endsWith(".java"));
    }

    private static Stream<Path> filesUnder(final Path root) {
        try(final Stream<Path> files = Files.walk(root)) {
            return files.filter(Files::isRegularFile).toList().stream();
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Test
    void scriptsAreNotWrittenInPython() {
        // Scripts with logic are written in Java or TypeScript, the languages the project already builds with.
        assertThat(Stream.of(Path.of("scripts"), Path.of(".githooks")).flatMap(SourceRulesTest::filesUnder))
                .isNotEmpty().noneMatch(file -> file.toString().endsWith(".py"));
    }

    private static String simpleName(final Path file) {
        return file.getFileName().toString().replace(".java", "");
    }

    private static String read(final Path file) {
        try {
            return Files.readString(file);
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Test
    void applicationTestsDoNotCallViewsModels() {
        // A *Model is what the REST layer returns; the service layer returns *Views.
        final List<Path> tests = MODULES.stream().flatMap(
                module -> javaFiles(TEST.resolve(module).resolve("application"))).toList();

        assertThat(tests).isNotEmpty()
                         .allSatisfy(file -> {
                             final String source = read(file);
                             assertThat(source).doesNotContainPattern(VIEW_CALLED_MODEL);
                             assertThat(METHOD_NAME.matcher(source).results().map(match -> match.group(1)))
                                     .noneMatch(name -> name.contains("Model"));
                         });
    }

    @Test
    void stepsThatOnlyAssertAStatusAreShared() {
        // Several phrases for one assertion are several annotations on one method, in CommonAssertions.
        assertThat(javaFiles(TEST.resolve("cucumber")).filter(file -> ! file.endsWith("CommonAssertions.java")))
                .isNotEmpty()
                .allSatisfy(file -> assertThat(read(file)).doesNotContainPattern(STATUS_ONLY_STEP));
    }

}
