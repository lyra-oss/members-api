/*
 * Removes a version that is no longer supported: the version X.Y.Z and its candidates.
 *
 *     java scripts/Retire.java plan <version>       lists what goes
 *     java scripts/Retire.java releases <version>   names its releases and their commits, as JSON
 *     java scripts/Retire.java artifacts <version>  deletes its images, their attestations and its GitHub releases
 *     java scripts/Retire.java tags <version>       deletes its tags
 *
 * Every one of them first refuses a version whose migrations are not all on main, unchanged, or whose release branch
 * would release it again. It needs a full clone and, but for "plan", "gh" with a token that may delete, "docker"
 * logged in to the registry and GITHUB_REPOSITORY.
 */
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

static final Pattern VERSION = Pattern.compile("(\\d+\\.\\d+)\\.\\d+");

void main(final String[] args)
        throws Exception {
    final Matcher version = VERSION.matcher(args.length == 2 ? args[1] : "");
    if(! version.matches() || ! List.of("plan", "releases", "artifacts", "tags").contains(args[0])) {
        this.fail("Usage: java scripts/Retire.java plan|releases|artifacts|tags <version X.Y.Z>");
    }
    // Exact names only: the pattern that git takes also matches other tags that start like a candidate's.
    final Pattern its = Pattern.compile("v" + Pattern.quote(args[1]) + "(-RC\\d+)?");
    final List<String> tags = GitHubBranch.git("tag", "--list", "v" + args[1], "v" + args[1] + "-RC*").lines()
                                          .filter(tag -> its.matcher(tag).matches()).toList();
    if(tags.isEmpty()) {
        this.fail(args[1] + " has no release and no candidate");
    }
    for(final String tag : tags) {
        this.requireItsMigrationsOnMain(tag);
    }
    this.requireThatTheBranchMovedOn(args[1], "release/v" + version.group(1) + ".x");
    switch(args[0]) {
        case "plan" -> {
            IO.println("Retiring " + args[1] + " cannot be undone. It removes the image, the attestations, the GitHub"
                       + " release and the tag of:\n");
            tags.forEach(tag -> IO.println("- `" + tag + "`"));
            IO.println("\nBranches, migrations and the database stay. An AWS environment that runs one of them loses"
                       + " the path of that major version.");
        }
        case "releases" -> this.printReleases(tags);
        case "artifacts" -> RetiredArtifacts.remove(tags);
        default -> {
            for(final String tag : tags) {
                GitHubBranch.run("gh", "api", "--method", "DELETE",
                                 GitHubBranch.repository() + "/git/refs/tags/" + tag);
                IO.println("- Deleted the tag `" + tag + "`.");
            }
        }
    }
}

// What AWS knows a release by: its version in an environment, and its commit in the image registry.
void printReleases(final List<String> tags)
        throws Exception {
    final List<String> releases = new ArrayList<>();
    for(final String tag : tags) {
        final String commit = GitHubBranch.git("rev-parse", "refs/tags/" + tag + "^{commit}").strip();
        releases.add("{\"release\":\"%s\",\"commit\":\"%s\"}".formatted(tag.substring(1), commit));
    }
    IO.println("[" + String.join(",", releases) + "]");
}

// The database stays, and the versions that are left must find in it nothing that main does not know.
void requireItsMigrationsOnMain(final String tag)
        throws Exception {
    final String changed = GitHubBranch.git("diff", "--no-renames", "--name-only", "--diff-filter=DM", tag,
                                            "origin/main", "--", "src/main/resources/db/migration");
    if(! changed.isEmpty()) {
        this.fail("These migrations of " + tag + " are not on main as they are:\n" + changed);
    }
}

// Else the next push to the branch would tag the retired version again.
void requireThatTheBranchMovedOn(final String version, final String branch)
        throws Exception {
    if(! GitHubBranch.git("for-each-ref", "refs/remotes/origin/" + branch).isEmpty()
       && new ReleasePom(GitHubBranch.git("show", "origin/" + branch + ":pom.xml")).version()
                                                                                   .equals(version + "-SNAPSHOT")) {
        this.fail(branch + " is still at " + version + "-SNAPSHOT: move it on first");
    }
}

void fail(final String reason) {
    System.err.println(reason);
    System.exit(1);
}
