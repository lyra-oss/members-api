package edu.lyra.members.api.environment;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.slf4j.LoggerFactory;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.output.Slf4jLogConsumer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;

import static edu.lyra.members.api.ApiRoot.API_PATH;

/**
 * The application under test, run as its own container on the same Docker network as PostgreSQL — the
 * deliverable the integration tests exercise.
 *
 * <p>Two flavours: {@link #jvmJar} packages {@code target/*.jar} (a plain JRE base image plus that one file) for
 * fast, every-push feedback; {@link #preBuiltImage} runs an already-built OCI image — in particular, the native image
 * {@code spring-boot:build-image} just produced — verifying the exact artifact that would be shipped.
 *
 * @author Esteban Cristóbal Rodríguez
 */
public final class ApplicationContainer
        extends GenericContainer<ApplicationContainer>
        implements DeployedApplication {

    private static final int      APPLICATION_PORT = 8080;
    private static final String   ALIAS            = "application";
    private static final Duration STARTUP_TIMEOUT  = Duration.ofMinutes(3);

    // The command that starts the application; empty when the image's own entry point does.
    private final List<String> commandPrefix;

    private ApplicationContainer(final DockerImageName image, final List<String> commandPrefix) {
        super(image);
        this.commandPrefix = commandPrefix;
    }

    /**
     * Packages the given jar into a plain JRE base image and runs it.
     *
     * @param jarFile the packaged Spring Boot jar (e.g. {@code target/members-api-0.1.0-SNAPSHOT.jar})
     *
     * @return the container, not yet configured with the rest of the environment or started
     */
    public static ApplicationContainer jvmJar(final Path jarFile) {
        //@formatter:off
        return new ApplicationContainer(DockerImageName.parse("eclipse-temurin:25-jre-noble"), List.of("java", "-jar", "/app.jar"))
                .withCopyFileToContainer(MountableFile.forHostPath(jarFile), "/app.jar");
        //@formatter:on
    }

    /**
     * Runs an already-built image directly — typically the one {@code spring-boot:build-image} just produced.
     *
     * @param imageReference the image reference, as loaded into the local Docker daemon
     *
     * @return the container, not yet configured with the rest of the environment or started
     */
    public static ApplicationContainer preBuiltImage(final String imageReference) {
        // No command: the image's own ENTRYPOINT (the buildpacks launcher) runs the application.
        return new ApplicationContainer(DockerImageName.parse(imageReference), List.of());
    }

    /**
     * Joins {@code network} and configures the application. The schema is not touched: the database is migrated before
     * this starts.
     *
     * @param network      the network PostgreSQL is reachable on
     * @param environment  the application's configuration
     *
     * @return this container
     */
    public ApplicationContainer withEnvironment(final Network network, final Map<String, String> environment) {
        //@formatter:off
        final ApplicationContainer container = this.withNetwork(network)
                   .withNetworkAliases(ALIAS)
                   .withExposedPorts(APPLICATION_PORT)
                   .withEnv(environment)
                   .withEnv("MANAGEMENT_OTLP_METRICS_EXPORT_ENABLED", "false")
                   .withStartupTimeout(STARTUP_TIMEOUT)
                   .withLogConsumer(new Slf4jLogConsumer(LoggerFactory.getLogger(ApplicationContainer.class)))
                   .waitingFor(Wait.forHttp(API_PATH + "/actuator/health").forStatusCode(200)
                                   .withStartupTimeout(STARTUP_TIMEOUT));
        return this.commandPrefix.isEmpty()
                ? container
                : container.withCommand(this.commandPrefix.toArray(String[]::new));
        //@formatter:on
    }

    @Override
    public String logs() {
        return this.getLogs();
    }

    @Override
    public String baseUrl() {
        return "http://%s:%d%s".formatted(this.getHost(), this.getMappedPort(APPLICATION_PORT), API_PATH);
    }

    @Override
    public String openTo(final GenericContainer<?> client) {
        return "http://%s:%d%s".formatted(ALIAS, APPLICATION_PORT, API_PATH);
    }

}
