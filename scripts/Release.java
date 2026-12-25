/*
 * The versions that a release takes, from the pom and the tags. It prints "key=value" lines for $GITHUB_OUTPUT.
 *
 *     java scripts/Release.java cut        on main: the release branch to create, and the version main moves to
 *     java scripts/Release.java candidate  on a release branch: the next candidate, or nothing if there is none to make
 *     java scripts/Release.java final      on a release branch: the final version, if the last candidate is this commit
 *
 * It needs the tags: a full clone.
 */
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.OptionalInt;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

static final Pattern SNAPSHOT = Pattern.compile("(\\d+)\\.(\\d+)\\.(\\d+)-SNAPSHOT");

void main(final String[] args)
        throws Exception {
    final String version = new ReleasePom(Files.readString(Path.of("pom.xml"))).version();
    final Matcher parts = SNAPSHOT.matcher(version);
    if(! parts.matches()) {
        this.fail("The version in pom.xml is " + version + ", not X.Y.Z-SNAPSHOT");
    }
    final String release = version.substring(0, version.indexOf('-'));
    final int    major   = Integer.parseInt(parts.group(1));
    final int    minor   = Integer.parseInt(parts.group(2));
    final int    patch   = Integer.parseInt(parts.group(3));
    switch(args.length == 1 ? args[0] : "") {
        case "cut" -> {
            IO.println("branch=release/v%d.%d.x".formatted(major, minor));
            IO.println("next=%d.%d.0-SNAPSHOT".formatted(major, minor + 1));
        }
        case "candidate" -> this.candidate(release, version);
        case "final" -> {
            this.requireTheLastCandidate(release);
            IO.println("version=" + release);
            IO.println("development=" + version);
            IO.println("next=%d.%d.%d-SNAPSHOT".formatted(major, minor, patch + 1));
        }
        default -> this.fail("Usage: java scripts/Release.java cut|candidate|final");
    }
}

// Nothing to print when the version is released already, when this commit has its candidate, or when nothing but the
// version moved since the last release.
void candidate(final String release, final String development)
        throws Exception {
    final OptionalInt last = this.lastCandidate(release);
    if(this.released(release) || last.isPresent() && this.isOfThisCommit(release, last.getAsInt())
       || this.onlyMovedPastTheReleaseBefore(release)) {
        return;
    }
    IO.println("version=%s-RC%d".formatted(release, last.orElse(0) + 1));
    IO.println("development=" + development);
}

// As the pull request that moves a branch on to its next patch version leaves it.
boolean onlyMovedPastTheReleaseBefore(final String release)
        throws Exception {
    final int    dot      = release.lastIndexOf('.') + 1;
    final String previous = release.substring(0, dot) + (Integer.parseInt(release.substring(dot)) - 1);
    final String then     = "v" + previous + "~1";
    return this.released(previous)
           && this.git("diff", "--name-only", then, "HEAD").equals("pom.xml\n")
           && new ReleasePom(this.git("show", then + ":pom.xml"))
                   .differsOnlyInVersionFrom(new ReleasePom(this.git("show", "HEAD:pom.xml")));
}

// The final version is the last candidate built again, so the branch must not have changed since.
void requireTheLastCandidate(final String release)
        throws Exception {
    if(this.released(release)) {
        this.fail(release + " is released already");
    }
    final OptionalInt last = this.lastCandidate(release);
    if(last.isEmpty()) {
        this.fail(release + " has no release candidate yet");
    }
    if(! this.isOfThisCommit(release, last.getAsInt())) {
        this.fail("The branch changed after " + release + "-RC" + last.getAsInt() + ": wait for the next candidate");
    }
}

boolean released(final String release)
        throws Exception {
    return ! this.git("tag", "--list", "v" + release).isBlank();
}

OptionalInt lastCandidate(final String release)
        throws Exception {
    final String prefix = "v" + release + "-RC";
    return this.git("tag", "--list", prefix + "*").lines()
               .mapToInt(tag -> Integer.parseInt(tag.substring(prefix.length()))).max();
}

// A tag sits one commit beside its branch.
boolean isOfThisCommit(final String release, final int candidate)
        throws Exception {
    return this.git("rev-parse", "v" + release + "-RC" + candidate + "~1").equals(this.git("rev-parse", "HEAD"));
}

String git(final String... arguments)
        throws Exception {
    final Process process = new ProcessBuilder(Stream.concat(Stream.of("git"), Stream.of(arguments)).toList())
            .redirectError(ProcessBuilder.Redirect.INHERIT).start();
    final String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    if(process.waitFor() != 0) {
        this.fail("git " + String.join(" ", arguments) + " failed");
    }
    return output;
}

void fail(final String reason) {
    System.err.println(reason);
    System.exit(1);
}
