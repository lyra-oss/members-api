/* What the releases of a version published on GitHub, and its deletion. Each step can run again after a failure. */
import java.util.List;

final class RetiredArtifacts {

    private static final String PACKAGE  = "members-api";
    private static final String REGISTRY = "ghcr.io/" + GitHub.owner() + "/" + PACKAGE;
    private static final String VERSIONS = "orgs/" + GitHub.owner() + "/packages/container/" + PACKAGE + "/versions";

    private final List<String>                tags;
    private final List<GitHubRecords.Image>   images   = GitHubRecords.images(VERSIONS);
    private final List<GitHubRecords.Release> releases = GitHubRecords.releases();

    // The tags of the releases.
    RetiredArtifacts(final List<String> tags) {
        this.tags = tags;
    }

    void delete() {
        this.requireThatNoOtherVersionHasTheImages();
        for(final String tag : this.tags) {
            this.images.stream().filter(image -> image.tags().contains(version(tag))).forEach(image -> {
                this.delete(image);
                IO.println("- Deleted the image of `" + tag + "` and its attestations.");
            });
            this.releases.stream().filter(release -> release.tag().equals(tag)).forEach(release -> {
                release.files().forEach(GitHubRecords::deleteAttestations);
                GitHub.delete(GitHub.repository() + "/releases/" + release.id());
                IO.println("- Deleted the GitHub release of `" + tag + "`.");
            });
        }
    }

    // All of them before anything is deleted.
    private void requireThatNoOtherVersionHasTheImages() {
        final List<String> retired = this.tags.stream().map(RetiredArtifacts::version).toList();
        for(final GitHubRecords.Image image : this.images) {
            if(image.tags().stream().anyMatch(retired::contains)
               && ! image.tags().stream().allMatch(tag -> retired.contains(tag) || tag.startsWith("sha-"))) {
                Commands.fail("The image " + image.digest() + " is also tagged " + image.tags());
            }
        }
    }

    // The image goes last: until it does, a new run finds it by its version, and through it the rest.
    private void delete(final GitHubRecords.Image image) {
        GitHubRecords.deleteAttestations(image.digest());
        // The registry keeps the attestations of an image in an index tagged after its digest.
        final String tag = image.digest().replace(':', '-');
        this.images.stream().filter(index -> index.tags().contains(tag)).forEach(index -> {
            final List<String> manifests = Commands.run(
                    "docker", "buildx", "imagetools", "inspect", REGISTRY + ":" + tag,
                    "--format", "{{range .Manifest.Manifests}}{{println .Digest}}{{end}}").lines().toList();
            this.images.stream().filter(manifest -> manifests.contains(manifest.digest()))
                       .forEach(RetiredArtifacts::deleteVersion);
            deleteVersion(index);
        });
        deleteVersion(image);
    }

    private static void deleteVersion(final GitHubRecords.Image image) {
        GitHub.delete(VERSIONS + "/" + image.id());
    }

    // What its image is tagged with.
    private static String version(final String tag) {
        return tag.substring(1);
    }

}
