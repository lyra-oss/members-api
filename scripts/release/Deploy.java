/*
 * Deploys a release to an environment on AWS, in place of what its major version runs there.
 *
 *     java scripts/release/Deploy.java <version>@<commit> <environment> <only newer: true|false>
 *
 * A deployment that a release starts by itself only moves forward: a patch of an older minor version must not replace a
 * newer one. One that a person starts may go back. Production takes final versions alone. It needs what
 * AwsEnvironment.java does, and "curl". It prints what the environment runs, and the log of Terraform apart from that.
 */
import java.util.List;
import java.util.Map;
import java.util.SortedMap;

void main(final String[] args) {
    if(args.length != 3 || ! List.of("true", "false").contains(args[2])) {
        Commands.fail("Usage: java scripts/release/Deploy.java <version>@<commit> <environment> <true|false>");
    }
    final ReleasedCommit release = ReleasedCommit.parse(args[0]);
    final String name = args[1];
    if(name.equals("production") && release.version().isCandidate()) {
        Commands.fail(release.version() + " is a candidate: production takes final versions alone");
    }
    final AwsEnvironment environment = new AwsEnvironment(name);
    final SortedMap<String, ReleasedCommit> services = environment.running();
    final String major = "v" + release.version().major();
    if(args[2].equals("true") && services.containsKey(major)
       && release.version().compareTo(services.get(major).version()) <= 0) {
        IO.println(major + " runs " + services.get(major).version() + " in " + name + ": " + release.version()
                   + " is not newer");
        return;
    }
    services.put(major, release);
    environment.run(services);
    final String url = environment.endpoint() + "/" + major;
    this.requireThatItAnswers(url);
    IO.println(name + " runs " + release.version() + " at " + url + "/");
}

void requireThatItAnswers(final String url) {
    Commands.show(Map.of(), "curl", "--fail", "--silent", "--show-error", "--retry", "10", "--retry-all-errors",
                  "--retry-delay", "6", "--url", url + "/actuator/health");
    // The entry point has a route of its own, which only AWS itself can prove.
    final String status = Commands.run("curl", "--silent", "--output", "/dev/null", "--write-out", "%{http_code}",
                                       "--url", url + "/");
    if(status.equals("404")) {
        Commands.fail("The entry point " + url + "/ is not found");
    }
}
