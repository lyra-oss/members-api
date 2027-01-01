package edu.lyra.members.api;

import org.junit.jupiter.api.Test;

import static edu.lyra.members.api.ApiRoot.API_PATH;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The hand-written Postman environment calls the version that is built here: the generator of the API artifacts writes
 * that into it, and CI, when it commits what the generator writes, takes the file with it.
 */
class PostmanEnvironmentConsistencyTest
        extends InfrastructureFixture {

    // A new major version changes the path: scripts/generate-api-artifacts.sh writes it here.
    @Test
    void theLocalEnvironmentCallsThisMajorVersion() {
        assertThat(read("postman/environments/local.environment.yaml"))
                .contains("value: http://localhost:8080" + API_PATH + "\n");
    }

    // The script stops, and commits nothing, when the generator changes a file that is not in its list.
    @Test
    void aRegenerationMayChangeAllThatTheGeneratorWrites() {
        final String generator = "scripts/generate-api-artifacts.sh";
        final String allowed = valueIn("scripts/commit-branch-patch.sh", "paths=\\((postman/[^)]+)\\)");

        assertThat(allowed.split("\\s+")).contains(
                "postman/collections", "postman/specs",
                valueIn(generator, "\nk6_client=(src/test/k6/generated)/"),
                valueIn(generator, "\npermissions=(\\S+)"),
                valueIn(generator, "\nenvironment=(\\S+)"));
    }

}
