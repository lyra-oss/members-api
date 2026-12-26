/* A release and its commit, which the image and what runs on AWS are known by. As text: "<version>@<commit>". */
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

record ReleasedCommit(ReleaseVersion version, String commit) {

    private static final Pattern TEXT = Pattern.compile("(.+)@([0-9a-f]{40})");

    // The commit that the tag of the release is at.
    static ReleasedCommit of(final ReleaseVersion version) {
        return new ReleasedCommit(version, Commands.git("rev-parse", "refs/tags/" + version.tag() + "^{commit}"));
    }

    static ReleasedCommit parse(final String text) {
        final Matcher parts = TEXT.matcher(text);
        final Optional<ReleaseVersion> version =
                parts.matches() ? ReleaseVersion.of(parts.group(1)) : Optional.empty();
        return new ReleasedCommit(version.orElseGet(() -> Commands.fail("\"" + text + "\" is no <version>@<commit>")),
                                  parts.group(2));
    }

    // In ECR.
    String imageTag() {
        return "sha-" + this.commit;
    }

    @Override
    public String toString() {
        return this.version + "@" + this.commit;
    }

}
