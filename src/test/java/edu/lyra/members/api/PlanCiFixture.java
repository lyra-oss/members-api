package edu.lyra.members.api;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/** Runs scripts/plan-ci.sh for the tests of what it decides. Tests run from the root of the repository. */
abstract class PlanCiFixture {

    /** Absolute, so that no command is looked up on the PATH; the shebang of the script picks the interpreter. */
    private static final Path SCRIPT = Path.of("scripts", "plan-ci.sh").toAbsolutePath();

    static Set<String> plan(final String mode, final String... files) {
        return plan(mode, Map.of(), files);
    }

    static Set<String> plan(final String mode, final Map<String, String> environment, final String... files) {
        final ProcessBuilder builder = new ProcessBuilder(SCRIPT.toString());
        builder.environment().keySet().removeIf(name -> name.startsWith("CI_"));
        builder.environment().put("CI_MODE", mode);
        builder.environment().putAll(environment);
        builder.redirectError(ProcessBuilder.Redirect.INHERIT);
        try {
            final Process process = builder.start();
            try(OutputStream input = process.getOutputStream()) {
                input.write(String.join("\n", files).getBytes(StandardCharsets.UTF_8));
            }
            final String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            assertThat(process.waitFor()).as("exit code of plan-ci.sh for %s", Arrays.toString(files)).isZero();
            return output.lines().filter(line -> line.endsWith("=true")).map(line -> line.split("=")[0])
                         .collect(Collectors.toSet());
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        } catch(final InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

}
