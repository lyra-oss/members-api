/* The commands that the release scripts run. One that fails ends the script, unless the script catches it. */
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

final class Commands {

    private Commands() {}

    static String git(final String... arguments) {
        return run(Stream.concat(Stream.of("git"), Stream.of(arguments)).toArray(String[]::new));
    }

    static boolean hasTag(final String tag) {
        return ! git("tag", "--list", tag).isEmpty();
    }

    // What the command prints, without the blanks around it.
    static String run(final String... command) {
        return new String(read(Map.of(), command), StandardCharsets.UTF_8).strip();
    }

    // What the command prints, as it is.
    static byte[] read(
            final Map<String, String> variables,
            final String... command
    ) {
        final ByteArrayOutputStream output = new ByteArrayOutputStream();
        if(execute(variables, output, command) != 0) {
            throw new IllegalStateException(command[0] + " " + command[1] + " failed: "
                                            + output.toString(StandardCharsets.UTF_8));
        }
        return output.toByteArray();
    }

    // Runs a command for what it does: what it prints goes to the log, apart from what the script itself prints.
    static void show(
            final Map<String, String> variables,
            final String... command
    ) {
        if(execute(variables, System.err, command) != 0) {
            throw new IllegalStateException(command[0] + " " + command[1] + " failed");
        }
    }

    // Ends the script. It returns a value only so that it can stand where one is expected.
    static <T> T fail(final String reason) {
        System.err.println(reason);
        System.exit(1);
        return null;
    }

    private static int execute(
            final Map<String, String> variables,
            final OutputStream output,
            final String... command
    ) {
        final ProcessBuilder builder = new ProcessBuilder(List.of(command))
                .redirectError(ProcessBuilder.Redirect.INHERIT);
        builder.environment().putAll(variables);
        try {
            final Process process = builder.start();
            process.getInputStream().transferTo(output);
            return process.waitFor();
        } catch(final IOException | InterruptedException e) {
            throw new IllegalStateException(command[0] + " did not run", e);
        }
    }

}
