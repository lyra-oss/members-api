/*
 * Opens the pull request that moves a branch to its next version, from the pom.xml as changed in the working tree.
 *
 *     java scripts/OpenVersionPullRequest.java <base branch> <version>
 *
 * The commit is made through GitHub's API with no author, so that GitHub signs it: the release branches and main
 * require signed commits. It needs "gh" with a token of the release app, and GITHUB_REPOSITORY.
 */
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.stream.Stream;

void main(final String[] args)
        throws Exception {
    if(args.length != 2) {
        this.fail("Usage: java scripts/OpenVersionPullRequest.java <base branch> <version>");
    }
    final String base       = args[0];
    final String version    = args[1];
    final String repository = "repos/" + System.getenv("GITHUB_REPOSITORY");
    // Not under release/: that name is the release branches' ruleset.
    final String branch     = "version/" + base.replace('/', '-') + "-" + version;
    final String title      = "build: start " + version;

    this.run("gh", "api", repository + "/git/refs", "-f", "ref=refs/heads/" + branch,
             "-f", "sha=" + this.run("git", "rev-parse", "HEAD"));
    this.run("gh", "api", "--method", "PUT", repository + "/contents/pom.xml", "-f", "message=" + title,
             "-f", "branch=" + branch, "-f", "sha=" + this.run("git", "rev-parse", "HEAD:pom.xml"),
             "-f", "content=" + Base64.getEncoder().encodeToString(Files.readAllBytes(Path.of("pom.xml"))));
    this.run("gh", "api", repository + "/pulls", "-f", "title=" + title, "-f", "head=" + branch,
             "-f", "base=" + base, "-f", "body=Moves `" + base + "` to " + version + ". Opened by the release.");
}

String run(final String... command)
        throws Exception {
    final Process process = new ProcessBuilder(Stream.of(command).toList())
            .redirectError(ProcessBuilder.Redirect.INHERIT).start();
    final String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    if(process.waitFor() != 0) {
        this.fail(command[0] + " " + command[1] + " failed: " + output);
    }
    return output.strip();
}

void fail(final String reason) {
    System.err.println(reason);
    System.exit(1);
}
