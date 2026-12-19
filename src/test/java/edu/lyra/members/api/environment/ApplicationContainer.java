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
        extends GenericContainer<ApplicationContainer> {

    private static final int      APPLICATION_PORT = 8080;
    private static final String   CONTEXT_PATH     = "/v0";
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
     * @param jarFile the packaged Spring Boot jar (e.g. {@code target/members-api-0.0.1-SNAPSHOT.jar})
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
     * The base URL a caller on the same Docker network (e.g. the k6 container {@code K6PerformanceSupport} runs) can
     * reach this container's API through, by the alias {@link #withEnvironment} joined it under - distinct from
     * {@link #baseUrl()}, which instead uses the randomly assigned host port a caller outside Docker needs.
     *
     * @param networkAlias the alias {@link #withEnvironment} was given
     *
     * @return the {@code http://<networkAlias>:8080<context path>} base URL
     */
    public static String networkUrl(final String networkAlias) {
        return "http://%s:%d%s".formatted(networkAlias, APPLICATION_PORT, CONTEXT_PATH);
    }

    /**
     * Joins {@code network}, and wires PostgreSQL connection details to its network alias, the token issuer, and the
     * metrics-export override the ITs need. The schema is not touched: the database is migrated before this starts.
     *
     * @param network           the network PostgreSQL is reachable on
     * @param networkAlias      the alias this container itself joins {@code network} under - reachable at
     *                          {@code http://<networkAlias>:8080} by any other container on it (e.g. the k6 container
     *                          {@code K6PerformanceSupport} runs)
     * @param postgresAlias     PostgreSQL's network alias
     * @param postgresDatabase  the database name
     * @param postgresUsername  the database username
     * @param postgresPassword  the database password
     * @param issuerUri         the issuer of the tokens the application accepts
     *
     * @return this container
     */
    public ApplicationContainer withEnvironment(
            final Network network,
            final String networkAlias,
            final String postgresAlias,
            final String postgresDatabase,
            final String postgresUsername,
            final String postgresPassword,
            final String issuerUri
    ) {
        //@formatter:off
        final Map<String, String> env = Map.of(
                "SPRING_DATASOURCE_URL",
                        "jdbc:postgresql://%s:5432/%s".formatted(postgresAlias, postgresDatabase),
                "SPRING_DATASOURCE_USERNAME", postgresUsername,
                "SPRING_DATASOURCE_PASSWORD", postgresPassword,
                "SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI", issuerUri,
                "MANAGEMENT_OTLP_METRICS_EXPORT_ENABLED", "false",
                // Pins the dialect and skips Hibernate's own eager JDBC-metadata connection at boot: this
                // deliverable only ever talks to PostgreSQL, so there is nothing for that connection to
                // auto-detect, and skipping it removes a startup-ordering dependency on PostgreSQL's readiness.
                "SPRING_JPA_PROPERTIES_HIBERNATE_DIALECT", "org.hibernate.dialect.PostgreSQLDialect",
                "SPRING_JPA_PROPERTIES_HIBERNATE_BOOT_ALLOW_JDBC_METADATA_ACCESS", "false");
        final ApplicationContainer container = this.withNetwork(network)
                   .withNetworkAliases(networkAlias)
                   .withExposedPorts(APPLICATION_PORT)
                   .withEnv(env)
                   .withStartupTimeout(STARTUP_TIMEOUT)
                   .withLogConsumer(new Slf4jLogConsumer(LoggerFactory.getLogger(ApplicationContainer.class)))
                   .waitingFor(Wait.forHttp(CONTEXT_PATH + "/actuator/health").forStatusCode(200)
                                   .withStartupTimeout(STARTUP_TIMEOUT));
        return this.commandPrefix.isEmpty()
                ? container
                : container.withCommand(this.commandPrefix.toArray(String[]::new));
        //@formatter:on
    }

    /**
     * The base URL the test JVM (outside Docker) can reach this container's API through.
     *
     * @return the {@code http://<host>:<mapped port><context path>} base URL
     */
    public String baseUrl() {
        return "http://%s:%d%s".formatted(this.getHost(), this.getMappedPort(APPLICATION_PORT), CONTEXT_PATH);
    }

}
