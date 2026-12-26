/*
 * Removes a version that is no longer supported: the version X.Y.Z and its candidates.
 *
 *     java scripts/release/Retire.java plan <version>       lists what goes
 *     java scripts/release/Retire.java releases <version>   names its releases and commits, for RetireFromAws.java
 *     java scripts/release/Retire.java artifacts <version>  deletes its images, their attestations and its releases on
 *                                                           GitHub
 *     java scripts/release/Retire.java tags <version>       deletes its tags
 *
 * Every one of them first refuses a version whose migrations are not all on main, unchanged, or whose release branch
 * would release it again. It needs a full clone and, to delete, "gh" with a token that may, "docker" logged in to the
 * registry and GITHUB_REPOSITORY.
 */
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

void main(final String[] args) {
    if(args.length != 2 || ! List.of("plan", "releases", "artifacts", "tags").contains(args[0])) {
        this.failWithTheUsage();
    }
    final ReleaseVersion version = ReleaseVersion.ofFinal(args[1]).orElseGet(this::failWithTheUsage);
    // The pattern that git takes also matches other tags that start like a candidate's.
    final List<String> tags = Commands.git("tag", "--list", version.tag(), version.tag() + "-RC*").lines()
                                      .filter(tag -> ReleaseVersion.ofTag(tag).isPresent()).toList();
    if(tags.isEmpty()) {
        Commands.fail(version + " has no release and no candidate");
    }
    tags.forEach(this::requireItsMigrationsOnMain);
    this.requireThatTheBranchMovedOn(version);
    switch(args[0]) {
        case "plan" -> this.printPlan(version, tags);
        case "releases" -> IO.println(tags.stream().map(ReleaseVersion::ofTag).flatMap(Optional::stream)
                                          .map(ReleasedCommit::of).map(ReleasedCommit::toString)
                                          .collect(Collectors.joining(" ")));
        case "artifacts" -> new RetiredArtifacts(tags).delete();
        case "tags" -> tags.forEach(tag -> {
            GitHub.delete(GitHub.repository() + "/git/refs/tags/" + tag);
            IO.println("- Deleted the tag `" + tag + "`.");
        });
    }
}

void printPlan(final ReleaseVersion version, final List<String> tags) {
    IO.println("Retiring " + version + " cannot be undone. It removes the image, the attestations, the GitHub release"
               + " and the tag of:\n");
    tags.forEach(tag -> IO.println("- `" + tag + "`"));
    IO.println("\nBranches, migrations and the database stay. An AWS environment that runs one of them loses the path"
               + " of that major version.");
}

// The database stays, and the versions that are left must find in it nothing that main does not know.
void requireItsMigrationsOnMain(final String tag) {
    final List<String> missing = ReleaseMigrations.missing(tag, "origin/main");
    if(! missing.isEmpty()) {
        Commands.fail("These migrations of " + tag + " are not on main as they are:\n" + String.join("\n", missing));
    }
}

// Else the next push to the branch would tag the retired version again.
void requireThatTheBranchMovedOn(final ReleaseVersion version) {
    final String branch = version.branch();
    if(! Commands.git("for-each-ref", "refs/remotes/origin/" + branch).isEmpty()
       && ReleasePom.at("origin/" + branch).version().equals(version.snapshot())) {
        Commands.fail(branch + " is still at " + version.snapshot() + ": move it on first");
    }
}

<T> T failWithTheUsage() {
    return Commands.fail("Usage: java scripts/release/Retire.java plan|releases|artifacts|tags <version X.Y.Z>");
}
