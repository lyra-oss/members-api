/* A release's version, X.Y.Z or X.Y.Z-RCn, in the order of the releases: a final one comes after all its candidates. */
import java.util.Comparator;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

record ReleaseVersion(int major, int minor, int patch, int candidate)
        implements Comparable<ReleaseVersion> {

    private static final int    FINAL    = Integer.MAX_VALUE;
    private static final String SNAPSHOT = "-SNAPSHOT";

    // No leading zeros: a version has one name only.
    private static final Pattern VERSION =
            Pattern.compile("(0|[1-9]\\d*)\\.(0|[1-9]\\d*)\\.(0|[1-9]\\d*)(?:-RC([1-9]\\d*))?");

    private static final Comparator<ReleaseVersion> ORDER = Comparator.comparingInt(ReleaseVersion::major)
                                                                      .thenComparingInt(ReleaseVersion::minor)
                                                                      .thenComparingInt(ReleaseVersion::patch)
                                                                      .thenComparingInt(ReleaseVersion::candidate);

    // Empty for what is no release.
    static Optional<ReleaseVersion> of(final String version) {
        final Matcher parts = VERSION.matcher(version);
        if(! parts.matches()) {
            return Optional.empty();
        }
        final String candidate = parts.group(4);
        return Optional.of(new ReleaseVersion(
                Integer.parseInt(parts.group(1)), Integer.parseInt(parts.group(2)), Integer.parseInt(parts.group(3)),
                candidate == null ? FINAL : Integer.parseInt(candidate)));
    }

    // Empty for a candidate too.
    static Optional<ReleaseVersion> ofFinal(final String version) {
        return of(version).filter(release -> ! release.isCandidate());
    }

    // The final version that a snapshot leads to. Empty for what is no X.Y.Z-SNAPSHOT.
    static Optional<ReleaseVersion> ofSnapshot(final String version) {
        return version.endsWith(SNAPSHOT) ? ofFinal(version.substring(0, version.length() - SNAPSHOT.length()))
                                          : Optional.empty();
    }

    // Empty for a tag that is no release's.
    static Optional<ReleaseVersion> ofTag(final String tag) {
        return tag.startsWith("v") ? of(tag.substring(1)) : Optional.empty();
    }

    boolean isCandidate() {
        return this.candidate != FINAL;
    }

    ReleaseVersion withCandidate(final int number) {
        return new ReleaseVersion(this.major, this.minor, this.patch, number);
    }

    ReleaseVersion withPatch(final int number) {
        return new ReleaseVersion(this.major, this.minor, number, FINAL);
    }

    ReleaseVersion nextMinor() {
        return new ReleaseVersion(this.major, this.minor + 1, 0, FINAL);
    }

    String tag() {
        return "v" + this;
    }

    String branch() {
        return "release/v%d.%d.x".formatted(this.major, this.minor);
    }

    String snapshot() {
        return this.withPatch(this.patch) + SNAPSHOT;
    }

    @Override
    public int compareTo(final ReleaseVersion other) {
        return ORDER.compare(this, other);
    }

    @Override
    public String toString() {
        return "%d.%d.%d".formatted(this.major, this.minor, this.patch)
               + (this.isCandidate() ? "-RC" + this.candidate : "");
    }

}
