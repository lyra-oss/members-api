package edu.lyra.members.api;

import org.junit.jupiter.api.Test;

import static edu.lyra.members.api.ApiRoot.API_PATH;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The hand-written Postman environment calls the version that is built here: the generator of the API artifacts writes
 * that into it, and the CI job that commits what the generator writes takes the file with it.
 */
class PostmanEnvironmentConsistencyTest
        extends InfrastructureFixture {

    // A new major version changes the path: scripts/generate-api-artifacts.sh writes it here.
    @Test
    void theLocalEnvironmentCallsThisMajorVersion() {
        assertThat(read("postman/environments/local.environment.yaml"))
                .contains("value: http://localhost:8080" + API_PATH + "\n");
    }

    // The job stops, and commits nothing, when the generator changes a file that it was not told to add.
    @Test
    void theRegenerationJobCommitsAllThatTheGeneratorWrites() {
        final String generator = "scripts/generate-api-artifacts.sh";
        final String job = read(".github/workflows/dependabot-fix.yml");
        final String added = job.substring(job.indexOf("`git add postman/")).split("`")[1];

        assertThat(added.split("\\s+")).contains(
                "postman/collections", "postman/specs",
                valueIn(generator, "\nk6_client=(src/test/k6/generated)/"),
                valueIn(generator, "\npermissions=(\\S+)"),
                valueIn(generator, "\nenvironment=(\\S+)"));
    }

}
