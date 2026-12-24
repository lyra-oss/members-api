package edu.lyra.members.api.environment;

import java.nio.file.Path;
import java.util.Map;

import org.testcontainers.containers.Network;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * The multi-container environment the {@code *IT} suite runs against: PostgreSQL and the application itself,
 * all on one Docker network — replacing {@code spring-boot-maven-plugin}'s {@code start}/{@code stop} goals (a forked
 * JVM process reading {@code compose.yml}-provisioned services by a hardcoded port) with the deliverable actually under
 * test.
 *
 * <p>Started once per JVM, on first use, and left running for every {@code *IT} class in the same Failsafe fork to
 * share — the well-known Testcontainers "singleton container" pattern. Cleanup is left to the Ryuk reaper
 * Testcontainers itself starts, the same way {@link TestEnvironmentConfiguration}
 * already relies on it for {@code spring-boot:test-run}.
 *
 * <p>The database is migrated before the application starts, as the release does ({@link DatabaseMigrator}); the
 * application itself only checks the schema, so every run also proves that check.
 *
 * <p>Which deliverable is exercised is controlled by the {@code it.image} system property Failsafe is configured to
 * pass: {@code "jvm"} (the default) packages {@code target/*.jar}; any other value is treated as an already-built OCI
 * image reference. Where it runs is the {@code it.platform} property: a container that serves HTTP itself, or, with
 * {@code "lambda"}, a Lambda function in an emulator of AWS ({@link LambdaApplication}).
 *
 * @author Esteban Cristóbal Rodríguez
 */
public final class IntegrationTestEnvironment {

    private static final String POSTGRES_ALIAS    = "postgres";
    private static final String POSTGRES_DATABASE = "members";
    private static final String POSTGRES_USERNAME = "members";
    private static final String POSTGRES_PASSWORD = "members";
    private static final String JVM               = "jvm";

    public static final Network              NETWORK     = Network.newNetwork();
    public static final PostgreSQLContainer  POSTGRES    = startPostgres();
    public static final DeployedApplication  APPLICATION = startApplication();

    private IntegrationTestEnvironment() {
    }

    private static PostgreSQLContainer startPostgres() {
        //@formatter:off
        final PostgreSQLContainer container = new PostgreSQLContainer(DockerImageName.parse("postgres:18.1"))
                .withDatabaseName(POSTGRES_DATABASE)
                .withUsername(POSTGRES_USERNAME)
                .withPassword(POSTGRES_PASSWORD)
                .withNetwork(NETWORK)
                .withNetworkAliases(POSTGRES_ALIAS);
        //@formatter:on
        container.start();
        // The release's step, before the application is deployed: the application only checks the schema.
        DatabaseMigrator.migrate(container.getJdbcUrl(), POSTGRES_USERNAME, POSTGRES_PASSWORD);
        return container;
    }

    private static DeployedApplication startApplication() {
        final String image = System.getProperty("it.image", JVM);
        if("lambda".equals(System.getProperty("it.platform"))) {
            if(JVM.equals(image)) {
                throw new IllegalStateException("Only an image runs on Lambda: set it.image too");
            }
            return LambdaApplication.deploy(NETWORK, image, configuration());
        }
        //@formatter:off
        final ApplicationContainer container = JVM.equals(image)
                ? ApplicationContainer.jvmJar(Path.of(System.getProperty("it.jarFile")))
                : ApplicationContainer.preBuiltImage(image);
        //@formatter:on
        container.withEnvironment(NETWORK, configuration()).start();
        return container;
    }

    /** What every deployment of the application is told: its database and who issues its tokens. */
    private static Map<String, String> configuration() {
        //@formatter:off
        return Map.of(
                "SPRING_DATASOURCE_URL", "jdbc:postgresql://%s:5432/%s".formatted(POSTGRES_ALIAS, POSTGRES_DATABASE),
                "SPRING_DATASOURCE_USERNAME", POSTGRES_USERNAME,
                "SPRING_DATASOURCE_PASSWORD", POSTGRES_PASSWORD,
                "SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI", Auth0Tenant.ISSUER,
                // Pins the dialect and skips Hibernate's own eager JDBC-metadata connection at boot: this
                // deliverable only ever talks to PostgreSQL, so there is nothing for that connection to
                // auto-detect, and skipping it removes a startup-ordering dependency on PostgreSQL's readiness.
                "SPRING_JPA_PROPERTIES_HIBERNATE_DIALECT", "org.hibernate.dialect.PostgreSQLDialect",
                "SPRING_JPA_PROPERTIES_HIBERNATE_BOOT_ALLOW_JDBC_METADATA_ACCESS", "false");
        //@formatter:on
    }

}
