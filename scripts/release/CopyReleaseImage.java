/*
 * Verifies that publish.yml published the image of a release from its tag and commit, and copies it from the GitHub
 * registry to ECR, under "sha-<commit>".
 *
 *     java scripts/release/CopyReleaseImage.java <version> <repository in ECR>
 *
 * Prints "release=<version>@<commit>" for $GITHUB_OUTPUT. It needs a full clone, "docker" logged in to both registries,
 * "gh" with a token that reads attestations, and GITHUB_REPOSITORY.
 */
import java.util.Map;
import java.util.Optional;

void main(final String[] args) {
    if(args.length != 2) {
        Commands.fail("Usage: java scripts/release/CopyReleaseImage.java <version> <repository in ECR>");
    }
    final ReleaseVersion version = ReleaseVersion.of(args[0]).orElseGet(
            () -> Commands.fail("\"" + args[0] + "\" is no release: X.Y.Z or X.Y.Z-RCn"));
    final EcrRepository target = EcrRepository.parse(args[1]);
    // Published, so with the migration package that AWS verifies.
    GitHub.api(GitHub.repository() + "/releases/tags/" + version.tag(), "--jq", ".id");
    final ReleasedCommit release = ReleasedCommit.of(version);
    final String built = this.digest(GitHub.images() + ":" + version);
    final String image = GitHub.images() + "@" + built;
    this.requireThatThisRepositoryPublishedIt(image, release);
    final String copied = this.copy(image, target.image(release));
    if(! copied.equals(built)) {
        Commands.fail("ECR has " + copied + " for this commit, not " + built);
    }
    IO.println("release=" + release);
}

void requireThatThisRepositoryPublishedIt(final String image, final ReleasedCommit release) {
    Commands.show(Map.of(), "gh", "attestation", "verify", "oci://" + image, "--repo", GitHub.nameWithOwner(),
                  "--signer-workflow", GitHub.nameWithOwner() + "/.github/workflows/publish.yml",
                  "--source-ref", "refs/tags/" + release.version().tag(), "--source-digest", release.commit(),
                  "--deny-self-hosted-runners");
}

// The digest of what ECR has under the tag in the end. ECR never moves a tag: an image that is there is left alone.
String copy(final String image, final String target) {
    final Optional<String> present = this.digestIfPresent(target);
    if(present.isPresent()) {
        return present.get();
    }
    try {
        Commands.show(Map.of(), "docker", "buildx", "imagetools", "create", "--prefer-index=false", "--tag", target,
                      image);
    } catch(final IllegalStateException e) {
        // The deployments of a final version to staging and production both copy it: the one that loses the race is
        // refused the tag, and the digest says whether it holds the same image.
        System.err.println("The copy failed: checking what ECR has");
    }
    return this.digest(target);
}

Optional<String> digestIfPresent(final String image) {
    try {
        return Optional.of(this.digest(image));
    } catch(final IllegalStateException e) {
        return Optional.empty();
    }
}

String digest(final String image) {
    return Commands.run("docker", "buildx", "imagetools", "inspect", image, "--format", "{{.Manifest.Digest}}");
}
