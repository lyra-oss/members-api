/*
 * Starts a bugfix branch from a released version.
 *
 *     java scripts/release/Bugfix.java plan <ticket> <version>    prints "key=value" lines for $GITHUB_OUTPUT
 *     java scripts/release/Bugfix.java create <ticket> <version>  makes the branch on GitHub, at the tag of the
 *                                                                 version, with the pom.xml of the working directory
 *
 * Both need the tags, and check the request. "create" needs "gh" with a token that may write contents, and
 * GITHUB_REPOSITORY.
 */
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

// What a branch name can hold: the ticket becomes part of one.
static final Pattern TICKET = Pattern.compile("[A-Za-z0-9]+(-[A-Za-z0-9]+)*");

void main(final String[] args)
        throws Exception {
    if(args.length != 3) {
        this.failWithTheUsage();
    }
    this.requireATicket(args[1]);
    final ReleaseVersion released = this.releaseWithNoLaterPatch(args[2]);
    final String branch = "bugfix/" + args[1];
    switch(args[0]) {
        case "plan" -> {
            IO.println("branch=" + branch);
            IO.println("tag=" + released.tag());
            IO.println("next=" + released.withPatch(released.patch() + 1).snapshot());
            IO.println("into=" + released.branch());
        }
        case "create" -> this.create(branch, released.tag());
        default -> this.failWithTheUsage();
    }
}

void requireATicket(final String ticket) {
    if(! TICKET.matcher(ticket).matches() || ticket.length() > 40) {
        Commands.fail("\"" + ticket + "\" is no ticket ID: letters, digits and single hyphens, at most 40");
    }
}

ReleaseVersion releaseWithNoLaterPatch(final String version) {
    final ReleaseVersion released = ReleaseVersion.ofFinal(version).filter(asked -> Commands.hasTag(asked.tag()))
            .orElseGet(() -> Commands.fail("\"" + version + "\" is no released version"));
    final ReleaseVersion next = released.withPatch(released.patch() + 1);
    if(Commands.hasTag(next.tag())) {
        Commands.fail(next + " is released already: start the bugfix from it");
    }
    return released;
}

// The release plugin moves the version and leaves the SCM tag at the released one.
void create(final String branch, final String tag)
        throws IOException {
    final Path   pom      = Path.of("pom.xml");
    final String released = "<tag>" + tag + "</tag>";
    final String content  = Files.readString(pom);
    if(! content.contains(released)) {
        Commands.fail(pom + " does not hold " + released);
    }
    Files.writeString(pom, content.replace(released, "<tag>HEAD</tag>"));
    GitHubBranch.withPom(branch, tag, pom, "build: start " + branch);
}

void failWithTheUsage() {
    Commands.fail("Usage: java scripts/release/Bugfix.java plan|create <ticket> <version>");
}
