/*
 * Says whether a release is to be deployed over the one that its live version runs.
 *
 *     java scripts/Deploy.java <version> <running version, or ""> <only newer: true|false>
 *
 * Prints "deploy=true" or "deploy=false" for $GITHUB_OUTPUT. A deployment that a release starts by itself only moves
 * forward: a patch of an older minor version must not replace a newer one. One that a person starts may go back.
 */
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

static final Pattern VERSION = Pattern.compile("(\\d+)\\.(\\d+)\\.(\\d+)(-RC(\\d+))?");

void main(final String[] args) {
    if(args.length != 3 || ! List.of("true", "false").contains(args[2])) {
        this.fail("Usage: java scripts/Deploy.java <version> <running version, or \"\"> <true|false>");
    }
    final List<Integer> asked = this.order(args[0]);
    if(args[1].isEmpty()) {
        IO.println("deploy=true");
        return;
    }
    final List<Integer> running = this.order(args[1]);
    if(! asked.getFirst().equals(running.getFirst())) {
        this.fail(args[0] + " and " + args[1] + " are not of the same major version");
    }
    IO.println("deploy=" + (args[2].equals("false") || this.compare(asked, running) > 0));
}

// The numbers to compare one after the other: a final version comes after all its candidates.
List<Integer> order(final String version) {
    final Matcher parts = VERSION.matcher(version);
    if(! parts.matches()) {
        this.fail("\"" + version + "\" is no release: X.Y.Z or X.Y.Z-RCn");
    }
    final String candidate = parts.group(5);
    return List.of(Integer.parseInt(parts.group(1)), Integer.parseInt(parts.group(2)), Integer.parseInt(parts.group(3)),
                   candidate == null ? Integer.MAX_VALUE : Integer.parseInt(candidate));
}

int compare(final List<Integer> left, final List<Integer> right) {
    for(int at = 0; at < left.size(); at++) {
        final int result = left.get(at).compareTo(right.get(at));
        if(result != 0) {
            return result;
        }
    }
    return 0;
}

void fail(final String message) {
    System.err.println(message);
    System.exit(1);
}
