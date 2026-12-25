/*
 * Starts a bugfix branch from a released version.
 *
 *     java scripts/Bugfix.java plan <ticket> <version>    prints "key=value" lines for $GITHUB_OUTPUT
 *     java scripts/Bugfix.java create <ticket> <version>  makes the branch on GitHub, at the tag of the version, with
 *                                                         the pom.xml of the working directory
 *
 * Both need the tags, and check the request. "create" needs "gh" with a token of the release app, and
 * GITHUB_REPOSITORY.
 */
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// What a branch name can hold: the ticket becomes part of one.
static final Pattern TICKET  = Pattern.compile("[A-Za-z0-9]+(-[A-Za-z0-9]+)*");
static final Pattern VERSION = Pattern.compile("(\\d+\\.\\d+)\\.(\\d+)");

void main(final String[] args)
        throws Exception {
    if(args.length != 3 || ! args[0].equals("plan") && ! args[0].equals("create")) {
        this.fail("Usage: java scripts/Bugfix.java plan|create <ticket> <version>");
    }
    final String next = this.check(args[1], args[2]);
    if(args[0].equals("create")) {
        this.create("bugfix/" + args[1], "v" + args[2]);
        return;
    }
    final String line = args[2].substring(0, args[2].lastIndexOf('.'));
    IO.println("branch=bugfix/" + args[1]);
    IO.println("tag=v" + args[2]);
    IO.println("next=" + next + "-SNAPSHOT");
    IO.println("into=release/v" + line + ".x");
}

// The version that the bugfix branch takes: the next patch of a release that has no later one.
String check(final String ticket, final String version)
        throws Exception {
    if(! TICKET.matcher(ticket).matches() || ticket.length() > 40) {
        this.fail("\"" + ticket + "\" is no ticket ID: letters, digits and single hyphens, at most 40");
    }
    final Matcher parts = VERSION.matcher(version);
    if(! parts.matches() || ! this.released(version)) {
        this.fail("\"" + version + "\" is no released version");
    }
    final String next = parts.group(1) + "." + (Integer.parseInt(parts.group(2)) + 1);
    if(this.released(next)) {
        this.fail(next + " is released already: start the bugfix from it");
    }
    return next;
}

// The release plugin moves the version and leaves the SCM tag at the released one.
void create(final String branch, final String tag)
        throws Exception {
    final Path   pom      = Path.of("pom.xml");
    final String released = "<tag>" + tag + "</tag>";
    final String content  = Files.readString(pom);
    if(! content.contains(released)) {
        this.fail(pom + " does not hold " + released);
    }
    Files.writeString(pom, content.replace(released, "<tag>HEAD</tag>"));
    GitHubBranch.withPom(branch, tag, pom, "build: start " + branch);
}

boolean released(final String version)
        throws Exception {
    return ! GitHubBranch.run("git", "tag", "--list", "v" + version).isBlank();
}

void fail(final String reason) {
    System.err.println(reason);
    System.exit(1);
}
