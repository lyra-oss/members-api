package edu.lyra.members.api;

import org.junit.jupiter.api.Test;

import static edu.lyra.members.api.ApiRoot.API_PATH;
import static org.assertj.core.api.Assertions.assertThat;

/** The hand-written Postman environment calls the version that is built here. */
class PostmanEnvironmentConsistencyTest
        extends InfrastructureFixture {

    // A new major version changes the path, and nothing generates this file.
    @Test
    void theLocalEnvironmentCallsThisMajorVersion() {
        assertThat(read("postman/environments/local.environment.yaml"))
                .contains("value: http://localhost:8080" + API_PATH + "\n");
    }

}
