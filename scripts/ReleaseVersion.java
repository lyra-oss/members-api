/* A release's version, X.Y.Z or X.Y.Z-RCn, in the order of the releases: a final one comes after all its candidates. */
import java.util.Comparator;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

record ReleaseVersion(int major, int minor, int patch, int candidate)
        implements Comparable<ReleaseVersion> {

    private static final Pattern VERSION = Pattern.compile("(\\d+)\\.(\\d+)\\.(\\d+)(-RC(\\d+))?");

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
        final String candidate = parts.group(5);
        return Optional.of(new ReleaseVersion(
                Integer.parseInt(parts.group(1)), Integer.parseInt(parts.group(2)), Integer.parseInt(parts.group(3)),
                candidate == null ? Integer.MAX_VALUE : Integer.parseInt(candidate)));
    }

    @Override
    public int compareTo(final ReleaseVersion other) {
        return ORDER.compare(this, other);
    }

}
