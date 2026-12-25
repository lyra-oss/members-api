/*
 * Says whether the commit to release has every migration of the releases before the version that it makes, unchanged.
 * The releases that run share one database, so a database that this release builds must serve the earlier ones too: the
 * migration of a fix on an older line is brought here first. Those of a newer line are not required, as nothing copies
 * them back.
 *
 *     java scripts/CheckReleaseMigrations.java      on a commit at X.Y.Z-SNAPSHOT, in a full clone
 */
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

static final String MIGRATIONS = "src/main/resources/db/migration";

static final String SNAPSHOT = "-SNAPSHOT";

void main()
        throws Exception {
    final String version = new ReleasePom(GitHubBranch.git("show", "HEAD:pom.xml")).version();
    final Optional<ReleaseVersion> next = version.endsWith(SNAPSHOT)
            ? ReleaseVersion.of(version.substring(0, version.length() - SNAPSHOT.length()))
            : Optional.empty();
    if(next.isEmpty()) {
        this.fail("The pom is at " + version + ", not at the X.Y.Z-SNAPSHOT of a commit that is to be released");
    }
    final List<String> missing = new ArrayList<>();
    for(final String tag : GitHubBranch.git("tag", "--list", "v*").lines().toList()) {
        if(ReleaseVersion.of(tag.substring(1)).filter(release -> release.compareTo(next.get()) <= 0).isPresent()) {
            GitHubBranch.git("diff", "--no-renames", "--name-only", "--diff-filter=DM", tag, "HEAD", "--", MIGRATIONS)
                        .lines().forEach(path -> missing.add("  " + path + " (as in " + tag + ")"));
        }
    }
    if(! missing.isEmpty()) {
        this.fail("These migrations of earlier releases are not here as they are. Bring them first, with the pull"
                  + " request that copies the fix:\n" + String.join("\n", missing));
    }
    IO.println("Every migration of the earlier releases is here.");
}

void fail(final String reason) {
    System.err.println(reason);
    System.exit(1);
}
