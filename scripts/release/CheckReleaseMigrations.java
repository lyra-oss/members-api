/*
 * Says whether the commit to release has every migration of the releases before the version that it makes, unchanged.
 * The releases that run share one database, so a database that this release builds must serve the earlier ones too: the
 * migration of a fix on an older line is brought here first. Those of a newer line are not required, as nothing copies
 * them back.
 *
 *     java scripts/release/CheckReleaseMigrations.java      on a commit at X.Y.Z-SNAPSHOT, in a full clone
 */
import java.util.List;
import java.util.Optional;

void main() {
    final String version = ReleasePom.at("HEAD").version();
    final ReleaseVersion next = ReleaseVersion.ofSnapshot(version).orElseGet(() -> Commands.fail(
            "The pom is at " + version + ", not at the X.Y.Z-SNAPSHOT of a commit that is to be released"));
    final List<String> missing = Commands.git("tag", "--list", "v*").lines()
            .map(ReleaseVersion::ofTag).flatMap(Optional::stream).filter(release -> release.compareTo(next) <= 0)
            .flatMap(release -> ReleaseMigrations.missing(release.tag(), "HEAD").stream()
                                                 .map(path -> "  " + path + " (as in " + release.tag() + ")"))
            .toList();
    if(! missing.isEmpty()) {
        Commands.fail("These migrations of earlier releases are not here as they are. Bring them first, with the pull"
                      + " request that copies the fix:\n" + String.join("\n", missing));
    }
    IO.println("Every migration of the earlier releases is here.");
}
