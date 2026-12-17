package edu.lyra.members.api;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

import edu.lyra.members.api.environment.Auth0Tenant;
import edu.lyra.members.api.environment.IntegrationTestEnvironment;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Runs the committed Postman collection's {@code Scenarios} folder against the real, containerized deliverable, with
 * the Postman CLI - the same command a developer runs to check the collection by hand. The scenarios touch every route
 * of the API at least once with its documented success status (the collection generator refuses to produce a
 * collection that doesn't), so this is the end-to-end check that routing, the security filter chain, authorization and
 * persistence are wired correctly - and that the collection, which doubles as the API's documentation, still tells
 * the truth.
 *
 * <p>The CLI runs on the host, not in a container: it has no official image, needs no login for a local collection,
 * and the host already reaches the application through the port Testcontainers publishes. The collection's own
 * pre-request script fetches the tokens from the Auth0 development tenant, as it would against any other
 * environment; the test client's id and the passwords are passed in here, never committed.
 *
 * <p>Skipped when the CLI isn't installed and the build isn't running in CI (where its absence is a failure to
 * report, not a reason to stay quiet).
 *
 * @author Esteban Cristóbal Rodríguez
 */
class PostmanCollectionIT {

    // On the PATH: CI installs it through Postman's GitHub Action (see .github/actions/setup-postman-cli).
    private static final String CLI = "postman";
    private static final Path COLLECTION  = Path.of("postman", "collections", "Lyra Members API");
    private static final Path ENVIRONMENT = Path.of("postman", "environments", "local.environment.yaml");

    // The personas of the environment file.
    private static final String ADMIN   = "school.admin@example.com";
    private static final String PARENT  = "smoke.parent@example.com";
    private static final String TEACHER = "smoke.teacher@example.com";

    private static final Path LOG         = Path.of("target", "postman", "scenarios.log");
    private static final long TIMEOUT_MIN = 5;

    @Test
    void everyScenarioPasses()
            throws IOException, InterruptedException {
        Assumptions.assumeTrue(isCliAvailable() || isCi(), "The Postman CLI isn't installed");
        //@formatter:off
        final List<String> command = List.of(CLI, "collection", "run", COLLECTION.toString(),
                "-i", "Scenarios",
                "--environment", ENVIRONMENT.toString(),
                "--env-var", "baseUrl=" + IntegrationTestEnvironment.APPLICATION.baseUrl(),
                "--env-var", "clientId=" + Auth0Tenant.clientId(),
                "--env-var", "adminPassword=" + Auth0Tenant.password(ADMIN),
                "--env-var", "parentPassword=" + Auth0Tenant.password(PARENT),
                "--env-var", "teacherPassword=" + Auth0Tenant.password(TEACHER));
        //@formatter:on
        Files.createDirectories(LOG.getParent());
        final Process process = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(LOG.toFile())
                                                           .start();
        assertTrue(process.waitFor(TIMEOUT_MIN, TimeUnit.MINUTES), "The collection run didn't finish in time");
        assertEquals(0, process.exitValue(), () -> "A scenario failed - see " + LOG + ":\n" + readLog());
    }

    private static boolean isCliAvailable() {
        try {
            final Process process = new ProcessBuilder(CLI, "--version").redirectErrorStream(true).start();
            return process.waitFor(30, TimeUnit.SECONDS) && process.exitValue() == 0;
        } catch(final IOException _) {
            return false;
        } catch(final InterruptedException _) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private static boolean isCi() {
        return "true".equals(System.getenv("CI"));
    }

    private static String readLog() {
        try {
            return Files.readString(LOG);
        } catch(final IOException e) {
            return "<log unreadable: " + e.getMessage() + ">";
        }
    }

}
