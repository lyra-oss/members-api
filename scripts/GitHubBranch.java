/* A new branch on GitHub with one commit that changes the pom, and the commands the release scripts run. */
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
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

    static String run(final String... command)
            throws Exception {
        final Process process = new ProcessBuilder(Stream.of(command).toList())
                .redirectError(ProcessBuilder.Redirect.INHERIT).start();
        final String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        if(process.waitFor() != 0) {
            throw new IllegalStateException(command[0] + " " + command[1] + " failed: " + output);
        }
        return output.strip();
    }

}
