package edu.lyra.members.api.environment;

import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * The deliverable under test, the image that {@code it.image} names or the jar, with its cache on: in a container next
 * to a PostgreSQL that logs every statement and a Valkey of its own.
 */
public final class CachedApplication
        implements AutoCloseable {

    private static final Pattern STATEMENT =
            Pattern.compile("(?i)(statement|execute [^:]*): *(select|insert|update|delete)\\b");

    private final Network              network  = Network.newNetwork();
    private final PostgreSQLContainer  database = new PostgreSQLContainer(
            DockerImageName.parse(IntegrationTestEnvironment.POSTGRES_IMAGE))
            .withNetwork(this.network).withNetworkAliases("postgres")
            .withCommand("postgres", "-c", "fsync=off", "-c", "log_statement=all");
    private final GenericContainer<?>  valkey   = new GenericContainer<>(IntegrationTestEnvironment.VALKEY_IMAGE)
            .withNetwork(this.network).withNetworkAliases("valkey").withExposedPorts(6379);
    private final ApplicationContainer application;

    public CachedApplication(final TokenIssuer issuer) {
        this.database.start();
        this.valkey.start();
        DatabaseMigrator.migrate(this.database.getJdbcUrl(), this.database.getUsername(), this.database.getPassword());
        final String image = System.getProperty("it.image", "jvm");
        this.application = "jvm".equals(image)
                ? ApplicationContainer.jvmJar(Path.of(System.getProperty("it.jarFile")))
                : ApplicationContainer.preBuiltImage(image);
        this.application.withEnvironment(this.network, Map.of(
                "SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI", issuer.url(),
                "SPRING_DATASOURCE_URL", "jdbc:postgresql://postgres:5432/" + this.database.getDatabaseName(),
                "SPRING_DATASOURCE_USERNAME", this.database.getUsername(),
                "SPRING_DATASOURCE_PASSWORD", this.database.getPassword(),
                "MEMBERS_CACHE_ENABLED", "true",
                "MEMBERS_CACHE_ADDRESS", "redis://valkey:6379")).withAccessToHost(true).start();
    }

    public String baseUrl() {
        return this.application.baseUrl();
    }

    public String logs() {
        return this.application.getLogs();
    }

    /** How many statements on the data the database gets while {@code action} runs. */
    public long statementsDuring(final Runnable action) {
        final String before = this.mark();
        action.run();
        final String after = this.mark();
        final long   end   = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        String       log   = this.database.getLogs();
        while(! log.contains(after)) {
            if(System.nanoTime() > end) {
                throw new IllegalStateException("The database never logged " + after);
            }
            log = this.database.getLogs();
        }
        return STATEMENT.matcher(log.substring(log.indexOf(before) + before.length(), log.indexOf(after)))
                        .results().count()
               - 1;
    }

    /** Puts a line of its own in the database's log, to count between two of them. */
    private String mark() {
        final String mark = "mark-" + UUID.randomUUID();
        try(var connection = DriverManager.getConnection(this.database.getJdbcUrl(), this.database.getUsername(),
                                                         this.database.getPassword());
            var statement = connection.prepareStatement("select cast(? as text)")) {
            statement.setString(1, mark);
            statement.execute();
        } catch(final SQLException failed) {
            throw new IllegalStateException("The database does not answer", failed);
        }
        return mark;
    }

    @Override
    public void close() {
        this.application.stop();
        this.valkey.stop();
        this.database.stop();
        this.network.close();
    }

}
