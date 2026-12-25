/* What the releases of a version published on GitHub, and its deletion. Each step can run again after a failure. */
import java.util.List;

final class RetiredArtifacts {

    private static final String PACKAGE = "members-api";

    private RetiredArtifacts() {}

    static void remove(final List<String> tags)
            throws Exception {
        final String repository = GitHubBranch.repository();
        final String owner = repository.split("/")[1];
        final String versions = "orgs/" + owner + "/packages/container/" + PACKAGE + "/versions";
        final List<GitHubRecords.Row> images = GitHubRecords.rows(versions + "?per_page=100",
                                      ".[] | [.id, .name, (.metadata.container.tags | join(\" \"))] | @tsv");
        final List<GitHubRecords.Row> releases = GitHubRecords.rows(repository + "/releases?per_page=100",
                                        ".[] | [.id, .tag_name, ([.assets[].digest // empty] | join(\" \"))] | @tsv");
        final List<String> retired = tags.stream().map(tag -> tag.substring(1)).toList();
        // All of them before anything is deleted.
        for(final GitHubRecords.Row image : images) {
            if(image.others().stream().anyMatch(retired::contains)
               && ! image.others().stream().allMatch(tag -> retired.contains(tag) || tag.startsWith("sha-"))) {
                throw new IllegalStateException("The image " + image.name() + " is also tagged " + image.others());
            }
        }
        for(final String tag : tags) {
            for(final GitHubRecords.Row image : images) {
                if(image.others().contains(tag.substring(1))) {
                    removeImage(owner, repository, versions, images, image);
                    IO.println("- Deleted the image of `" + tag + "` and its attestations.");
                }
            }
            for(final GitHubRecords.Row release : releases) {
                if(release.name().equals(tag)) {
                    for(final String file : release.others()) {
                        GitHubRecords.removeAttestations(owner, repository, file);
                    }
                    GitHubBranch.run("gh", "api", "--method", "DELETE", repository + "/releases/" + release.id());
                    IO.println("- Deleted the GitHub release of `" + tag + "`.");
                }
            }
        }
    }

    // The image goes last: until it does, a new run finds it by its version, and through it the rest.
    private static void removeImage(
            final String owner,
            final String repository,
            final String versions,
            final List<GitHubRecords.Row> images,
            final GitHubRecords.Row image
    )
            throws Exception {
        GitHubRecords.removeAttestations(owner, repository, image.name());
        // The registry keeps the attestations of an image in an index tagged after its digest.
        final String tag = image.name().replace(':', '-');
        for(final GitHubRecords.Row index : images) {
            if(index.others().contains(tag)) {
                final List<String> manifests = GitHubBranch.run(
                        "docker", "buildx", "imagetools", "inspect", "ghcr.io/" + owner + "/" + PACKAGE + ":" + tag,
                        "--format", "{{range .Manifest.Manifests}}{{println .Digest}}{{end}}").lines().toList();
                for(final GitHubRecords.Row manifest : images) {
                    if(manifests.contains(manifest.name())) {
                        GitHubRecords.delete(versions + "/" + manifest.id());
                    }
                }
                GitHubRecords.delete(versions + "/" + index.id());
            }
        }
        GitHubRecords.delete(versions + "/" + image.id());
    }

}
