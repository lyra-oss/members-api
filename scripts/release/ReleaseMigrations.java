/* The migrations of a release, which must stay as they are wherever its database goes. */
import java.util.List;

final class ReleaseMigrations {

    private static final String FOLDER = "src/main/resources/db/migration";

    private ReleaseMigrations() {}

    // The paths of those that "release" has and "revision" lacks or changed.
    static List<String> missing(
            final String release,
            final String revision
    ) {
        return Commands.git("diff", "--no-renames", "--name-only", "--diff-filter=DM", release, revision, "--", FOLDER)
                       .lines().toList();
    }

}
