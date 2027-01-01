/*
 * The deployments of the Stack of the environments (infra/aws), and the file that tells them what to run. That file is
 * written before each upload, and git does not keep it.
 */
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

final class Deployments {

    static final Path FILE   = Path.of("infra", "aws", "deployments.tfdeploy.hcl");
    static final Path SCRIPT = Path.of("scripts", "aws-stack.sh");

    private static final Path    RELEASES = FILE.resolveSibling("releases.tfdeploy.hcl");
    private static final Pattern NAME     = Pattern.compile("(?m)^deployment \"([a-z]+)\"");

    private Deployments() {}

    static List<String> names() {
        try {
            return NAME.matcher(Files.readString(FILE)).results().map(found -> found.group(1)).toList();
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // What every deployment runs: nothing else goes into the file, and all of it is checked first.
    static void write(final Map<String, SortedMap<String, ReleasedCommit>> environments) {
        final String repository = EcrRepository.parse(String.valueOf(System.getenv("IMAGE_REPOSITORY"))).url();
        final String services = environments.entrySet().stream()
                .map(environment -> "    %s = %s".formatted(environment.getKey(), object(environment.getValue())))
                .collect(Collectors.joining("\n"));
        try {
            Files.writeString(RELEASES, """
                    locals {
                      image_repository = "%s"
                      services = {
                    %s
                      }
                    }
                    """.formatted(repository, services));
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String object(final SortedMap<String, ReleasedCommit> services) {
        return services.entrySet().stream().map(Deployments::entry).collect(Collectors.joining(", ", "{", "}"));
    }

    private static String entry(final Map.Entry<String, ReleasedCommit> service) {
        if(! service.getKey().matches("v[0-9]+")) {
            Commands.fail("\"" + service.getKey() + "\" is no live version");
        }
        return "\"%s\" : { \"release\" : \"%s\", \"commit\" : \"%s\" }".formatted(
                service.getKey(), service.getValue().version(), service.getValue().commit());
    }

}
