/*
 * Says whether a release is to be deployed over the one that its live version runs.
 *
 *     java scripts/Deploy.java <version> <running version, or ""> <only newer: true|false> <environment>
 *
 * Prints "deploy=true" or "deploy=false" for $GITHUB_OUTPUT. A deployment that a release starts by itself only moves
 * forward: a patch of an older minor version must not replace a newer one. One that a person starts may go back.
 * Production takes final versions alone.
 */
import java.util.List;

void main(final String[] args) {
    if(args.length != 4 || ! List.of("true", "false").contains(args[2])) {
        this.fail("Usage: java scripts/Deploy.java <version> <running version, or \"\"> <true|false> <environment>");
    }
    final ReleaseVersion asked = this.version(args[0]);
    if(args[3].equals("production") && asked.candidate() != Integer.MAX_VALUE) {
        this.fail(args[0] + " is a candidate: production takes final versions alone");
    }
    if(args[1].isEmpty()) {
        IO.println("deploy=true");
        return;
    }
    final ReleaseVersion running = this.version(args[1]);
    if(asked.major() != running.major()) {
        this.fail(args[0] + " and " + args[1] + " are not of the same major version");
    }
    IO.println("deploy=" + (args[2].equals("false") || asked.compareTo(running) > 0));
}

ReleaseVersion version(final String version) {
    return ReleaseVersion.of(version).orElseGet(() -> {
        this.fail("\"" + version + "\" is no release: X.Y.Z or X.Y.Z-RCn");
        return null;
    });
}

void fail(final String message) {
    System.err.println(message);
    System.exit(1);
}
