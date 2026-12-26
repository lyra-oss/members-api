/* GitHub's API as the release scripts call it, through "gh", for the repository in GITHUB_REPOSITORY. */
import java.util.stream.Stream;

final class GitHub {

    // "owner/name", as GitHub Actions gives it.
    private static final String REPOSITORY = System.getenv("GITHUB_REPOSITORY");

    private GitHub() {}

    // Its path in the API.
    static String repository() {
        return "repos/" + REPOSITORY;
    }

    // "owner/name".
    static String nameWithOwner() {
        return REPOSITORY;
    }

    static String owner() {
        return REPOSITORY.substring(0, REPOSITORY.indexOf('/'));
    }

    // Where its images are, in GitHub's registry: a package named after it.
    static String images() {
        return "ghcr.io/" + REPOSITORY;
    }

    // The path in the API of what that package holds.
    static String imageVersions() {
        return "orgs/" + owner() + "/packages/container/" + REPOSITORY.substring(owner().length() + 1) + "/versions";
    }

    static String api(final String... arguments) {
        return Commands.run(Stream.concat(Stream.of("gh", "api"), Stream.of(arguments)).toArray(String[]::new));
    }

    static void delete(final String path) {
        api("--method", "DELETE", path);
    }

}
