/*
 * Fails unless the commit checked out may be published as a release under a tag: the tag is "v" and the pom's version
 * (X.Y.Z, or X.Y.Z-RCn for a candidate), and the commit is a release branch's commit with only the pom changed, which
 * is what "mvnw release:prepare" tags. So only what a release branch holds is released.
 *
 *     java scripts/CheckReleaseTag.java <tag>
 *
 * It needs the release branches as "origin/release/*": a full clone.
 */
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.xpath.XPathFactory;

static final Pattern RELEASE = Pattern.compile("v(\\d+\\.\\d+\\.\\d+(-RC[1-9]\\d*)?)");

void main(final String[] args)
        throws Exception {
    final Matcher tag = RELEASE.matcher(args.length == 1 ? args[0] : "");
    if(! tag.matches()) {
        this.fail("A release tag is vX.Y.Z, or vX.Y.Z-RCn for a candidate");
    }
    final DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
    // A pom has no DTD: refusing one leaves no entity to expand (XXE).
    factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
    final String version = XPathFactory.newInstance().newXPath().evaluate(
            "/project/version", factory.newDocumentBuilder().parse(Path.of("pom.xml").toFile()));
    if(! tag.group(1).equals(version)) {
        this.fail("The tag is " + args[0] + ", but the version in pom.xml is " + version);
    }
    if(this.git("branch", "--remotes", "--contains", "HEAD~1", "--list", "origin/release/*").isBlank()) {
        this.fail("The tagged commit does not come from a release branch");
    }
    final List<String> changed = this.git("diff", "--name-only", "HEAD~1", "HEAD").lines().toList();
    if(! changed.equals(List.of("pom.xml"))) {
        this.fail("The tagged commit changes more than the version: " + changed);
    }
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
    IO.println(reason);
    System.exit(1);
}
