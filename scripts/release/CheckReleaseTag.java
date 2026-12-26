/*
 * Fails unless the commit checked out may be published as a release under a tag: the tag is "v" and the pom's version
 * (X.Y.Z, or X.Y.Z-RCn for a candidate), and the commit is a release branch's commit with only the pom changed, which
 * is what "mvnw release:prepare" tags. So only what a release branch holds is released.
 *
 *     java scripts/release/CheckReleaseTag.java <tag>
 *
 * It needs the release branches as "origin/release/*": a full clone.
 */
void main(final String[] args)
        throws Exception {
    final ReleaseVersion release = ReleaseVersion.ofTag(args.length == 1 ? args[0] : "").orElseGet(
            () -> Commands.fail("A release tag is vX.Y.Z, or vX.Y.Z-RCn for a candidate"));
    final String version = ReleasePom.ofTheWorkingDirectory().version();
    if(! release.toString().equals(version)) {
        Commands.fail("The tag is " + release.tag() + ", but the version in pom.xml is " + version);
    }
    if(Commands.git("branch", "--remotes", "--contains", "HEAD~1", "--list", "origin/release/*").isEmpty()) {
        Commands.fail("The tagged commit does not come from a release branch");
    }
    final String changed = Commands.git("diff", "--name-only", "HEAD~1", "HEAD");
    if(! changed.equals("pom.xml")) {
        Commands.fail("The tagged commit changes more than the version:\n" + changed);
    }
}
