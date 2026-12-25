/*
 * Opens the pull request that moves a branch to its next version, from the pom.xml as changed in the working tree.
 *
 *     java scripts/OpenVersionPullRequest.java <base branch> <version>
 *
 * It needs "gh" with a token of the release app, and GITHUB_REPOSITORY.
 */
import java.nio.file.Path;

void main(final String[] args)
        throws Exception {
    if(args.length != 2) {
        System.err.println("Usage: java scripts/OpenVersionPullRequest.java <base branch> <version>");
        System.exit(1);
    }
    final String base    = args[0];
    final String version = args[1];
    // Not under release/: that name is the release branches' ruleset.
    final String branch  = "version/" + base.replace('/', '-') + "-" + version;
    final String title   = "build: start " + version;

    GitHubBranch.withPom(branch, "HEAD", Path.of("pom.xml"), title);
    GitHubBranch.run("gh", "api", GitHubBranch.repository() + "/pulls", "-f", "title=" + title,
                     "-f", "head=" + branch, "-f", "base=" + base,
                     "-f", "body=Moves `" + base + "` to " + version + ". Opened by the release.");
}
