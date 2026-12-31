package edu.lyra.members.api.environment;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Properties;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.lifecycle.Startables;

import static edu.lyra.members.api.ApiRoot.API_PATH;
import static edu.lyra.members.api.ApiRoot.MAJOR;

/**
 * The application under test, run as it is on AWS, in an emulator ({@link Floci}): a Lambda function behind an API
 * Gateway HTTP API, with its database in RDS and a network around both. The Terraform roots that create them there
 * create them here, under {@code infra/aws}, with the permissions they have there and in the order of a first release:
 * the registry, the image in it, and then the environment, which migrates the database before it creates the function.
 *
 * <p>Two properties say how many milliseconds the network adds to an answer, as a number or a range to choose from each
 * time ({@link Latency}): {@code it.latency.database}, on the way from the database to the function, and
 * {@code it.latency.client}, from API Gateway to who made the request.
 */
public final class LambdaApplication
        implements DeployedApplication {

    private static final Path     AWS          = Path.of("infra", "aws");
    // What differs on the emulator, laid over it.
    private static final Path     AWS_ON_FLOCI = Path.of("src", "test", "resources", "floci", "aws");
    private static final Path     TRUST        = Path.of("src", "test", "resources", "floci", "trust");
    // The first request starts the application, and API Gateway waits this long for it.
    private static final Duration COLD_START   = Duration.ofSeconds(30);

    // On AWS a round trip takes some 0.3 to 0.6 ms inside a zone and 0.4 to 1.5 ms between two. The database is in one
    // zone, and the function runs in two.
    private static final Latency DATABASE_LATENCY = Latency.parse(System.getProperty("it.latency.database", "0-1"));
    private static final Latency CLIENT_LATENCY   = Latency.parse(System.getProperty("it.latency.client", "0"));

    private final SlowedConnection connection;
    // Floci tells the APIs it serves apart by the host name of the request, as API Gateway does.
    private final String           host;

    private final Floci            floci;

    private LambdaApplication(final Floci floci, final SlowedConnection connection, final String host) {
        this.floci      = floci;
        this.connection = connection;
        this.host       = host;
    }

    /**
     * Starts the emulator and releases the application to it.
     *
     * @param network the network the emulator is reachable on
     * @param image   the application's image, as loaded into the local Docker daemon
     *
     * @return the application, once it answers
     */
    public static LambdaApplication deploy(final Network network, final String image) {
        final Floci floci = Floci.startedOn(network);
        final Release release = release(floci, image, commit());
        // Before the first request, which has the function connect to the database.
        final SlowedConnection toDatabase = floci.toDatabase(release.databaseHost(), DATABASE_LATENCY);
        final SlowedConnection toApi      = floci.toApis(CLIENT_LATENCY);
        Startables.deepStart(toDatabase, toApi).join();
        final String            apiHost     = URI.create(release.endpoint()).getHost();
        final LambdaApplication application = new LambdaApplication(floci, toApi, apiHost);
        application.checkItAnswers();
        toDatabase.checkItIsUsed();
        floci.checkTheFunctionLogsAsOnAws();
        return application;
    }

    /** A first release, in an account that has just got its trust. */
    private static Release release(final Floci floci, final String image, final String commit) {
        try(TerraformRoot trust = new TerraformRoot(floci, TRUST);
            TerraformRoot registry = new TerraformRoot(floci, AWS, AWS_ON_FLOCI);
            TerraformRoot environment = new TerraformRoot(floci, AWS, AWS_ON_FLOCI)) {
            trust.with(AWS.resolve("trust.yml")).start();
            trust.apply();
            // The emulator is one account, so no other one needs the images.
            registry.in("registry").withEnv("TF_VAR_environment_account_ids", "[]").start();
            registry.apply();
            final String repository = registry.output("repository_url");
            Floci.push(image, repository, "sha-" + commit);
            environment.in("environment")
                       .trusting(floci.databaseCa())
                       .withEnv("TF_VAR_environment", "staging")
                       .withEnv("TF_VAR_image_repository", repository)
                       // Floci's migration step takes the files from the commit, so the release is only a name.
                       .withEnv("TF_VAR_services",
                                "{\"%s\":{\"release\":\"%s.1.0\",\"commit\":\"%s\"}}"
                                        .formatted(MAJOR, MAJOR.substring(1), commit))
                       .start();
            environment.apply();
            return new Release(environment.output("endpoint"), environment.output("database_host"));
        }
    }

    /** The commit under test. The migrations come from it, on GitHub, so it has to be pushed. */
    private static String commit() {
        try(InputStream git = LambdaApplication.class.getResourceAsStream("/git.properties")) {
            final Properties properties = new Properties();
            properties.load(git);
            return properties.getProperty("git.commit.id");
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void checkItAnswers() {
        final Request request = new Request.Builder().url(this.baseUrl() + "/actuator/health").build();
        final OkHttpClient http = new OkHttpClient.Builder().readTimeout(COLD_START).build();
        try(Response response = http.newCall(request).execute()) {
            if(! response.isSuccessful()) {
                // Why is in the emulator's log, which has the function's too (Floci).
                throw new IllegalStateException("The function answered %d: %s".formatted(
                        response.code(), response.body().string()));
            }
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public String baseUrl() {
        return "http://%s:%d%s".formatted(this.host, this.connection.mappedPort(), API_PATH);
    }

    @Override
    public String logs() {
        return this.floci.getLogs();
    }

    private record Release(String endpoint, String databaseHost) {

    }

    @Override
    public String openTo(final GenericContainer<?> client) {
        client.withExtraHost(this.host, this.connection.address());
        return "http://%s:%d%s".formatted(this.host, Floci.API_PORT, API_PATH);
    }

}
