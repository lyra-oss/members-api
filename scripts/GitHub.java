/* GitHub's API as the release scripts call it, through "gh", for the repository in GITHUB_REPOSITORY. */
import java.util.stream.Stream;

final class GitHub {

    // "owner/name", as GitHub Actions gives it.
    private static final String REPOSITORY = System.getenv("GITHUB_REPOSITORY");

    private GitHub() {}

    static String repository() {
        return "repos/" + REPOSITORY;
    }

    static String owner() {
        return REPOSITORY.substring(0, REPOSITORY.indexOf('/'));
    }

    static String api(final String... arguments) {
        return Commands.run(Stream.concat(Stream.of("gh", "api"), Stream.of(arguments)).toArray(String[]::new));
    }

    static void delete(final String path) {
        api("--method", "DELETE", path);
    }

}
