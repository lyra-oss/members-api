/*
 * Fails when line or branch coverage is below 90 %, overall or on the code added since a base revision.
 *
 *     java scripts/CheckCoverage.java [base]      (default: origin/main)
 *
 * It reads the report of the last test run, so run ./mvnw verify, or ./mvnw test jacoco:report, first.
 *
 * Generated code is left out the way SonarCloud leaves it out: the files of the pom's sonar.coverage.exclusions are
 * skipped, and only what the report attributes to a source line counts, which drops the methods Hibernate's enhancer
 * adds to the entities. JaCoCo already leaves out Lombok's (see lombok.config).
 */

import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

static final int     MINIMUM = 90;
static final String  SOURCES = "src/main/java";
static final Path    REPORT  = Path.of("target/site/jacoco/jacoco.xml");
static final Pattern HUNK    = Pattern.compile("@@ -\\S+ \\+(\\d+)(?:,(\\d+))? @@.*");

record Line(String file, int number, int coveredInstructions, int missedBranches, int coveredBranches) {}

void main(final String[] args)
        throws Exception {
    final List<Line>                everything = this.measuredLines();
    final Map<String, Set<Integer>> added      = this.addedSince(args.length > 0 ? args[0] : "origin/main");
    final List<Line>                newCode    = everything.stream().filter(
            line -> added.getOrDefault(line.file(), Set.of()).contains(line.number())).toList();

    final boolean overallPasses = this.passes("overall", everything);
    final boolean newCodePasses = this.passes("new code", newCode);
    if(! (overallPasses && newCodePasses)) {
        this.fail(1, "Coverage is below " + MINIMUM + " %");
    }
}

List<Line> measuredLines()
        throws Exception {
    if(! Files.isRegularFile(REPORT)) {
        this.fail(2, "No " + REPORT + ": run ./mvnw test jacoco:report -Dmaven.build.cache.enabled=false first");
    }
    final DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
    // The report names a DTD that is not shipped next to it.
    factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
    final List<Pattern> skipped = this.exclusions();
    return this.elements(factory.newDocumentBuilder().parse(REPORT.toFile()).getDocumentElement(), "package")
               .flatMap(module -> this.elements(module, "sourcefile").flatMap(source -> {
                   final String file = "%s/%s/%s".formatted(SOURCES, module.getAttribute("name"),
                                                            source.getAttribute("name"));
                   return skipped.stream().anyMatch(pattern -> pattern.matcher(file).matches()) ?
                          Stream.empty() : this.elements(source, "line").map(line -> new Line(
                           file, this.number(line, "nr"), this.number(line, "ci"), this.number(line, "mb"),
                           this.number(line, "cb")));
               })).toList();
}

// The pom's Ant-style patterns: "**/" is any number of directories, "*" anything within one.
List<Pattern> exclusions()
        throws IOException {
    final Matcher listed = Pattern.compile("(?s)<sonar\\.coverage\\.exclusions>(.*?)</")
                                  .matcher(Files.readString(Path.of("pom.xml")));
    if(! listed.find()) {
        this.fail(2, "pom.xml has no sonar.coverage.exclusions");
    }
    return Arrays.stream(listed.group(1).split(",")).map(glob -> Pattern.compile(
            Arrays.stream(glob.strip().split("\\*\\*/", -1))
                  .map(part -> Arrays.stream(part.split("\\*", -1)).map(Pattern::quote)
                                     .collect(Collectors.joining("[^/]*")))
                  .collect(Collectors.joining("(?:.*/)?")))).toList();
}

Stream<Element> elements(final Element parent, final String tag) {
    final NodeList nodes = parent.getElementsByTagName(tag);
    return IntStream.range(0, nodes.getLength()).mapToObj(index -> (Element) nodes.item(index));
}

int number(final Element element, final String attribute) {
    return Integer.parseInt(element.getAttribute(attribute));
}

// The line numbers added to each source file since the branch left the base, uncommitted and untracked ones included.
Map<String, Set<Integer>> addedSince(final String base)
        throws Exception {
    final Map<String, Set<Integer>> added = new HashMap<>();
    final String since = this.git("merge-base", base, "HEAD").strip();
    String file = "";
    for(final String line : this.git("diff", "--unified=0", "--find-renames", "--no-prefix", "--no-ext-diff", since,
                                     "--", SOURCES).lines().toList()) {
        final Matcher hunk = HUNK.matcher(line);
        if(line.startsWith("+++ ")) {
            file = line.substring("+++ ".length());
        } else if(hunk.matches()) {
            final int start = Integer.parseInt(hunk.group(1));
            final int count = hunk.group(2) == null ? 1 : Integer.parseInt(hunk.group(2));
            IntStream.range(start, start + count)
                     .forEach(added.computeIfAbsent(file, _ -> new HashSet<>())::add);
        }
    }
    for(final String untracked : this.git("ls-files", "--others", "--exclude-standard", "--", SOURCES).lines()
                                     .toList()) {
        added.put(untracked, IntStream.rangeClosed(1, Files.readAllLines(Path.of(untracked)).size()).boxed()
                                      .collect(Collectors.toSet()));
    }
    return added;
}

String git(final String... arguments)
        throws Exception {
    final Process process = new ProcessBuilder(Stream.concat(Stream.of("git"), Stream.of(arguments)).toList())
            .redirectError(ProcessBuilder.Redirect.INHERIT).start();
    final String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    if(process.waitFor() != 0) {
        this.fail(2, "git " + String.join(" ", arguments) + " failed");
    }
    return output;
}

// Prints one scope's line and branch coverage, and what is missing from it if it falls short.
boolean passes(final String scope, final List<Line> lines) {
    final boolean enoughLines = this.print(
            scope, "lines", lines.stream().filter(line -> line.coveredInstructions() > 0).count(), lines.size());
    final boolean enoughBranches = this.print(
            scope, "branches", lines.stream().mapToLong(Line::coveredBranches).sum(),
            lines.stream().mapToLong(line -> line.missedBranches() + line.coveredBranches()).sum());
    if(! (enoughLines && enoughBranches)) {
        lines.stream().filter(line -> line.coveredInstructions() == 0 || line.missedBranches() > 0).forEach(
                line -> IO.println("    %s: %s:%d".formatted(
                        line.coveredInstructions() == 0 ? "not run" : line.missedBranches() + " branch(es) missed",
                        line.file(), line.number())));
    }
    return enoughLines && enoughBranches;
}

boolean print(final String scope, final String kind, final long covered, final long total) {
    final double ratio = total == 0 ? 100 : 100.0 * covered / total;
    IO.println(String.format(Locale.ROOT, "%-9s %-9s %5d/%-5d %5.1f %%", scope, kind, covered, total, ratio));
    return ratio >= MINIMUM;
}

void fail(final int status, final String reason) {
    IO.println(reason);
    System.exit(status);
}
