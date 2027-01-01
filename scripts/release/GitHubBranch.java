/* A new branch on GitHub with one commit that changes the pom. */
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;

final class GitHubBranch {

    private GitHubBranch() {}

    // The commit is made through GitHub's API with no author, so that GitHub signs it: the release branches and main
    // require signed commits. It needs "gh" with a token that may write contents.
    static void withPom(
            final String branch,
            final String from,
            final Path pom,
            final String message
    )
            throws IOException {
        GitHub.api(GitHub.repository() + "/git/refs", "-f", "ref=refs/heads/" + branch,
                   "-f", "sha=" + Commands.git("rev-parse", from + "^{commit}"));
        GitHub.api("--method", "PUT", GitHub.repository() + "/contents/pom.xml", "-f", "message=" + message,
                   "-f", "branch=" + branch, "-f", "sha=" + Commands.git("rev-parse", from + ":pom.xml"),
                   "-f", "content=" + Base64.getEncoder().encodeToString(Files.readAllBytes(pom)));
    }

}
