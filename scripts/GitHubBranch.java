/* A new branch on GitHub with one commit that changes the pom, and the commands the release scripts run. */
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Map;
import java.util.stream.Stream;

final class GitHubBranch {

    private GitHubBranch() {}

    // The commit is made through GitHub's API with no author, so that GitHub signs it: the release branches and main
    // require signed commits. It needs "gh" with a token of the release app.
    static void withPom(
            final String branch,
            final String from,
            final Path pom,
            final String message
    )
            throws Exception {
        final String repository = repository();
        run("gh", "api", repository + "/git/refs", "-f", "ref=refs/heads/" + branch,
            "-f", "sha=" + run("git", "rev-parse", from + "^{commit}"));
        run("gh", "api", "--method", "PUT", repository + "/contents/pom.xml", "-f", "message=" + message,
            "-f", "branch=" + branch, "-f", "sha=" + run("git", "rev-parse", from + ":pom.xml"),
            "-f", "content=" + Base64.getEncoder().encodeToString(Files.readAllBytes(pom)));
    }

    static String repository() {
        return "repos/" + System.getenv("GITHUB_REPOSITORY");
    }

    static String git(final String... arguments)
            throws Exception {
        return run(Stream.concat(Stream.of("git"), Stream.of(arguments)).toArray(String[]::new));
    }

    static String run(final String... command)
            throws Exception {
        return new String(read(Map.of(), command), StandardCharsets.UTF_8).strip();
    }

    static byte[] read(
            final Map<String, String> variables,
            final String... command
    )
            throws Exception {
        final ProcessBuilder builder = new ProcessBuilder(Stream.of(command).toList())
                .redirectError(ProcessBuilder.Redirect.INHERIT);
        builder.environment().putAll(variables);
        final Process process = builder.start();
        final byte[] output = process.getInputStream().readAllBytes();
        if(process.waitFor() != 0) {
            throw new IllegalStateException(command[0] + " " + command[1] + " failed: "
                                            + new String(output, StandardCharsets.UTF_8));
        }
        return output;
    }

}
