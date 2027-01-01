package edu.lyra.members.api.release;

import java.io.IOException;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

import lombok.experimental.UtilityClass;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The scripts of {@code scripts/release}, compiled once for all the tests: {@code java scripts/release/Name.java}
 * compiles one every time, which takes ten times as long as running it.
 */
@UtilityClass
class Scripts {

    private static final Path CLASSES = compile();

    static List<String> command(final String name, final String... arguments) {
        final String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        return Stream.concat(Stream.of(java, "-cp", CLASSES.toString(), name), Stream.of(arguments)).toList();
    }

    private static Path compile() {
        final JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        final StringWriter messages = new StringWriter();
        try(var files = compiler.getStandardFileManager(null, null, null);
            Stream<Path> scripts = Files.list(Path.of("scripts", "release"))) {
            final Path classes = Files.createTempDirectory(Path.of("target"), "scripts").toAbsolutePath();
            final List<Path> sources = scripts.filter(script -> script.toString().endsWith(".java")).toList();
            final boolean compiled = compiler.getTask(messages, files, null, List.of("-d", classes.toString()), null,
                                                      files.getJavaFileObjectsFromPaths(sources)).call();
            assertThat(compiled).as(messages.toString()).isTrue();
            return classes;
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

}
