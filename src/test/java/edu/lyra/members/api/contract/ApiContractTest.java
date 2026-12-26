package edu.lyra.members.api.contract;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import com.github.dockerjava.api.DockerClient;
import edu.lyra.members.api.config.web.ApiBasePath;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.jdbc.Sql;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.startupcheck.StartupCheckStrategy;
import org.testcontainers.utility.DockerStatus;
import org.testcontainers.utility.MountableFile;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Compares the application with its own OpenAPI description: Schemathesis generates requests from it, right and wrong,
 * and checks that every answer is one that it documents. A finding is a defect of the application or of its
 * description, and comes with the request that shows it.
 *
 * <p>No request may leave an error of the server in the log either: whatever a client sends is answered, and not logged
 * with a stack trace.
 *
 * <p>The requests are always the same ones. To look further, change them or ask for more:
 * {@code ./mvnw test -Dtest=ApiContractTest -Dcontract.seed=7 -Dcontract.examples=200}.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = "springdoc.api-docs.enabled=true")
@Import(ContractConfiguration.class)
@Sql("/contract/test-data.sql")
@EnabledIf("dockerIsHereOrThisIsCi")
@ExtendWith(OutputCaptureExtension.class)
@Tag("spring")
class ApiContractTest {

    private static final String   IMAGE   = "schemathesis/schemathesis:4.36.5";
    private static final String   HOST    = "host.docker.internal";
    private static final Path     REPORT  = Path.of("target", "contract", "schemathesis.log");
    private static final Duration TIMEOUT = Duration.ofMinutes(15);

    @Autowired
    private ApiBasePath apiBasePath;

    @LocalServerPort
    private int port;

    // Without Docker it is skipped, but never in CI: a check that does not run must not look like one that passed.
    static boolean dockerIsHereOrThisIsCi() {
        return "true".equals(System.getenv("CI")) || DockerClientFactory.instance().isDockerAvailable();
    }

    @Test
    void theApplicationDoesWhatItsDescriptionSays(final CapturedOutput log)
            throws IOException {
        final String api = "http://%s:%d%s".formatted(HOST, this.port, this.apiBasePath.contextPath());
        //@formatter:off
        try(GenericContainer<?> schemathesis = new GenericContainer<>(IMAGE)
                .withExtraHost(HOST, "host-gateway")
                // The image's Python has no global lock, and then loses the result of some connections.
                .withEnv("PYTHON_GIL", "1")
                .withCopyFileToContainer(MountableFile.forClasspathResource("contract/schemathesis.toml"),
                        "/app/schemathesis.toml")
                .withCommand("--no-color", "run", api + "/v3/api-docs", "--url", api,
                        "--header", "Authorization: Bearer " + ContractConfiguration.TOKEN,
                        "--seed", System.getProperty("contract.seed", "1"),
                        "--max-examples", System.getProperty("contract.examples", "20"),
                        "--workers", "4", "--continue-on-failure")
                .withStartupCheckStrategy(new UntilItEnds().withTimeout(TIMEOUT))) {
            //@formatter:on
            schemathesis.start();
            final String report = schemathesis.getLogs();
            Files.createDirectories(REPORT.getParent());
            Files.writeString(REPORT, report);
            assertThat(schemathesis.getCurrentContainerInfo().getState().getExitCodeLong()).as(report).isZero();
            assertThat(log.toString()).as("the log of the application").contains("Tomcat started")
                                      .doesNotContain("Servlet.service() for servlet");
        }
    }

    /** Whatever its result is: a failure still has a report to read. */
    private static final class UntilItEnds
            extends StartupCheckStrategy {

        @Override
        public StartupStatus checkStartupState(final DockerClient docker, final String containerId) {
            return DockerStatus.isContainerStopped(this.getCurrentState(docker, containerId)) ?
                   StartupStatus.SUCCESSFUL : StartupStatus.NOT_YET_KNOWN;
        }

    }

}
