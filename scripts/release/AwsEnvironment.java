/*
 * An environment on AWS: a deployment of the Stack (infra/aws), which scripts/aws-stack.sh drives in HCP Terraform. It
 * needs what that script does and, to change the environment, IMAGE_REPOSITORY.
 */
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

final class AwsEnvironment {

    private final String name;

    private SortedMap<String, ReleasedCommit> found;

    AwsEnvironment(final String name) {
        if(! name.matches("[a-z]+")) {
            Commands.fail("\"" + name + "\" is no environment");
        }
        if(! Deployments.names().contains(name)) {
            Commands.fail("The Stack has no deployment " + name + " (" + Deployments.FILE + ")");
        }
        this.name = name;
    }

    // The release of each live version, such as "v0", as the last change that worked recorded it. It is read once: what
    // a change may delete must follow from what the change was made from.
    SortedMap<String, ReleasedCommit> running() {
        if(this.found == null) {
            this.found = this.read();
        }
        return new TreeMap<>(this.found);
    }

    private SortedMap<String, ReleasedCommit> read() {
        final String rows = this.output(
                ".services // {} | to_entries[] | \"\\(.key) \\(.value.release)@\\(.value.commit)\"");
        return rows.lines().map(row -> row.split(" ")).collect(Collectors.toMap(
                row -> row[0], row -> ReleasedCommit.parse(row[1]), (one, other) -> one, TreeMap::new));
    }

    // Leaves these live versions running, and no other.
    void run(final SortedMap<String, ReleasedCommit> services) {
        // One upload makes a run for every environment, so it says what each of them runs.
        final Map<String, SortedMap<String, ReleasedCommit>> all = new TreeMap<>(Map.of(this.name, services));
        Deployments.names().forEach(other -> all.computeIfAbsent(other, each -> new AwsEnvironment(each).running()));
        final Stream<String> removed =
                this.running().keySet().stream().filter(major -> ! services.containsKey(major));
        Deployments.write(all);
        Commands.show(Map.of(), Stream.concat(Stream.of("bash", Deployments.SCRIPT.toString(), "apply", this.name),
                                              removed).toArray(String[]::new));
    }

    // Fails unless this live version answers, with the entry point of the API. It needs "curl".
    String requireThatItAnswers(final String major) {
        final String url = this.endpoint() + "/" + major;
        Commands.show(Map.of(), "curl", "--fail", "--silent", "--show-error", "--retry", "10", "--retry-all-errors",
                      "--retry-delay", "6", "--url", url + "/actuator/health");
        // The entry point has a route of its own, which only AWS itself can prove.
        final String status = Commands.run("curl", "--silent", "--output", "/dev/null", "--write-out", "%{http_code}",
                                           "--url", url + "/");
        if(status.equals("404")) {
            Commands.fail("The entry point " + url + "/ is not found");
        }
        return url;
    }

    // The base URL of its API, without a live version.
    String endpoint() {
        return this.output(".endpoint // empty");
    }

    private String output(final String filter) {
        final String outputs = new String(
                Commands.read(Map.of(), "bash", Deployments.SCRIPT.toString(), "outputs", this.name),
                StandardCharsets.UTF_8);
        return Commands.run("jq", "--null-input", "--raw-output", "--argjson", "outputs", outputs,
                            "$outputs | " + filter);
    }

}
