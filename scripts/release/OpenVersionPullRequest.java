/*
 * Asks for the pull request that moves a branch to its next version, with the pom.xml as changed in the working tree.
 *
 *     java scripts/release/OpenVersionPullRequest.java <base branch> <version>
 *
 * It needs "gh" with a token that may write contents and actions, and GITHUB_REPOSITORY.
 */
import java.nio.file.Path;

void main(final String[] args)
        throws Exception {
    if(args.length != 2) {
        Commands.fail("Usage: java scripts/release/OpenVersionPullRequest.java <base branch> <version>");
    }
    final String base    = args[0];
    final String version = args[1];
    // Not under release/: that name is the release branches' ruleset.
    final String branch  = "version/" + base.replace('/', '-') + "-" + version;
    final String title   = "build: start " + version;

    GitHubBranch.withPom(branch, "HEAD", Path.of("pom.xml"), title);
    GitHub.askForPullRequest(branch, base, title, "Moves `" + base + "` to " + version + ". Opened by the release.");
}
