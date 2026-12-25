/*
 * Starts a bugfix branch from a released version.
 *
 *     java scripts/Bugfix.java plan <ticket> <version>      prints "key=value" lines for $GITHUB_OUTPUT
 *     java scripts/Bugfix.java create <branch> <tag> <pom>  makes the branch on GitHub, at the tag, with that pom
 *
 * "plan" needs the tags. "create" needs "gh" with a token of the release app, and GITHUB_REPOSITORY.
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
    if(args.length == 3 && args[0].equals("plan")) {
        this.plan(args[1], args[2]);
    } else if(args.length == 4 && args[0].equals("create")) {
        this.create(args[1], args[2], Path.of(args[3]));
    } else {
        this.fail("Usage: java scripts/Bugfix.java plan <ticket> <version> | create <branch> <tag> <pom>");
    }
}

void plan(final String ticket, final String version)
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
    IO.println("branch=bugfix/" + ticket);
    IO.println("tag=v" + version);
    IO.println("next=" + next + "-SNAPSHOT");
    IO.println("into=release/v" + parts.group(1) + ".x");
}

// The release plugin moves the version and leaves the SCM tag at the released one.
void create(final String branch, final String tag, final Path pom)
        throws Exception {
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
