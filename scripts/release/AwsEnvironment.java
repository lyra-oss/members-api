/*
 * An environment on AWS, through its Terraform workspace (infra/aws/environment). It needs "terraform", "jq", the
 * variables of HCP Terraform and, to change it, TF_VAR_image_repository.
 */
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

final class AwsEnvironment {

    private static final String ROOT = "-chdir=infra/aws/environment";

    private final Map<String, String> variables;

    AwsEnvironment(final String name) {
        if(! name.matches("[a-z]+")) {
            Commands.fail("\"" + name + "\" is no environment");
        }
        this.variables = Map.of("TF_WORKSPACE", "members-api-" + name, "TF_VAR_environment", name);
        Commands.show(this.variables, "terraform", ROOT, "init");
    }

    // The release of each live version, such as "v0", as it last recorded it after a change that worked.
    SortedMap<String, ReleasedCommit> running() {
        final String rows = Commands.run(
                "jq", "--null-input", "--raw-output", "--argjson", "outputs", this.output("-json"),
                "$outputs.services.value // {} | to_entries[] | \"\\(.key) \\(.value.release)@\\(.value.commit)\"");
        return rows.lines().map(row -> row.split(" ")).collect(Collectors.toMap(
                row -> row[0], row -> ReleasedCommit.parse(row[1]), (one, other) -> one, TreeMap::new));
    }

    // Leaves these live versions running, and no other.
    void run(final SortedMap<String, ReleasedCommit> services) {
        final Map<String, String> all = new HashMap<>(this.variables);
        all.put("TF_VAR_services", services.entrySet().stream()
                .map(service -> "\"%s\":{\"release\":\"%s\",\"commit\":\"%s\"}".formatted(
                        service.getKey(), service.getValue().version(), service.getValue().commit()))
                .collect(Collectors.joining(",", "{", "}")));
        Commands.show(all, "terraform", ROOT, "apply", "-auto-approve");
    }

    // The base URL of its API, without a live version.
    String endpoint() {
        return this.output("-raw", "endpoint");
    }

    private String output(final String... arguments) {
        final String[] command = Stream.concat(Stream.of("terraform", ROOT, "output"), Stream.of(arguments))
                                       .toArray(String[]::new);
        return new String(Commands.read(this.variables, command), StandardCharsets.UTF_8).strip();
    }

}
