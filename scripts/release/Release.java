/*
 * The versions that a release takes, from the pom and the tags. It prints "key=value" lines for $GITHUB_OUTPUT.
 *
 *     java scripts/release/Release.java cut        on main: the release branch to create, and main's next version
 *     java scripts/release/Release.java candidate  on a release branch: the next candidate, or nothing if none is due
 *     java scripts/release/Release.java final      on a release branch: the final version, if this commit is the last
 *                                                  candidate
 *
 * It needs the tags: a full clone.
 */
import java.util.Comparator;
import java.util.Optional;

void main(final String[] args)
        throws Exception {
    final String version = ReleasePom.ofTheWorkingDirectory().version();
    final ReleaseVersion release = ReleaseVersion.ofSnapshot(version).orElseGet(
            () -> Commands.fail("The version in pom.xml is " + version + ", not X.Y.Z-SNAPSHOT"));
    switch(args.length == 1 ? args[0] : "") {
        case "cut" -> {
            IO.println("branch=" + release.branch());
            IO.println("next=" + release.nextMinor().snapshot());
        }
        case "candidate" -> this.candidate(release);
        case "final" -> {
            this.requireTheLastCandidate(release);
            IO.println("version=" + release);
            IO.println("development=" + release.snapshot());
            IO.println("next=" + release.withPatch(release.patch() + 1).snapshot());
        }
        default -> Commands.fail("Usage: java scripts/release/Release.java cut|candidate|final");
    }
}

// Nothing to print when the version is released already, when this commit has its candidate, or when nothing but the
// version moved since the last release.
void candidate(final ReleaseVersion release) {
    final Optional<ReleaseVersion> last = this.lastCandidate(release);
    if(Commands.hasTag(release.tag()) || last.filter(this::isOfThisCommit).isPresent()
       || this.onlyMovedPastTheReleaseBefore(release)) {
        return;
    }
    IO.println("version=" + release.withCandidate(last.map(ReleaseVersion::candidate).orElse(0) + 1));
    IO.println("development=" + release.snapshot());
}

// As the pull request that moves a branch on to its next patch version leaves it.
boolean onlyMovedPastTheReleaseBefore(final ReleaseVersion release) {
    final String previous = release.withPatch(release.patch() - 1).tag();
    final String then     = previous + "~1";
    return Commands.hasTag(previous)
           && Commands.git("diff", "--name-only", then, "HEAD").equals("pom.xml")
           && ReleasePom.at(then).differsOnlyInVersionFrom(ReleasePom.at("HEAD"));
}

// The final version is the last candidate built again, so the branch must not have changed since.
void requireTheLastCandidate(final ReleaseVersion release) {
    if(Commands.hasTag(release.tag())) {
        Commands.fail(release + " is released already");
    }
    final ReleaseVersion last = this.lastCandidate(release).orElseGet(
            () -> Commands.fail(release + " has no release candidate yet"));
    if(! this.isOfThisCommit(last)) {
        Commands.fail("The branch changed after " + last + ": wait for the next candidate");
    }
}

Optional<ReleaseVersion> lastCandidate(final ReleaseVersion release) {
    return Commands.git("tag", "--list", release.tag() + "-RC*").lines()
                   .map(ReleaseVersion::ofTag).flatMap(Optional::stream).max(Comparator.naturalOrder());
}

// A tag sits one commit beside its branch.
boolean isOfThisCommit(final ReleaseVersion candidate) {
    return Commands.git("rev-parse", candidate.tag() + "~1").equals(Commands.git("rev-parse", "HEAD"));
}
