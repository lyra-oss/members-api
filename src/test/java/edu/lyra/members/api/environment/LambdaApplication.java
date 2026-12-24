package edu.lyra.members.api.environment;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.Properties;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import tools.jackson.databind.ObjectMapper;

/**
 * The application under test, run as it is on AWS, in an emulator ({@link Floci}): a Lambda function behind an API
 * Gateway HTTP API, with its database in RDS and a network around both. The Terraform modules that create them there
 * create them here, {@code infra/aws/modules}, in the order of a first release: the registry, the image in it, and then
 * the rest, which migrates the database before it creates the function.
 */
public final class LambdaApplication
        implements DeployedApplication {

    private static final String   CONTEXT_PATH = "/v0";
    private static final int      API_PORT     = URI.create(Floci.URL).getPort();
    private static final Path     REGISTRY     = Path.of("infra", "aws", "modules", "registry");
    private static final Path     API          = Path.of("infra", "aws", "modules", "api");
    // What the emulator lacks and the module needs.
    private static final Path     API_ON_FLOCI = Path.of("src", "test", "resources", "floci", "api");
    // The first request starts the application, and API Gateway waits this long for it.
    private static final Duration COLD_START   = Duration.ofSeconds(30);

    private final Floci   floci;
    private final Network network;
    // Floci tells the APIs it serves apart by the host name of the request, as API Gateway does.
    private final String  host;

    private LambdaApplication(final Floci floci, final Network network, final String host) {
        this.floci   = floci;
        this.network = network;
        this.host    = host;
    }

    /**
     * Starts the emulator and releases the application to it.
     *
     * @param network     the network the emulator is reachable on
     * @param image       the application's image, as loaded into the local Docker daemon
     * @param environment the application's configuration, on top of what the module sets
     *
     * @return the application, once it answers
     */
    public static LambdaApplication deploy(
            final Network network,
            final String image,
            final Map<String, String> environment
    ) {
        final Floci floci = new Floci(network);
        floci.start();
        final String commit = commit();
        final String tag = "sha-" + commit;
        final String repository = new TerraformModule(REGISTRY)
                .apply(network, Floci.URL, Map.of()).at("/repository_url/value").asString();
        Floci.push(image, repository, tag);
        final String endpoint = new TerraformModule(API, API_ON_FLOCI).apply(network, Floci.URL, Map.of(
                "image_uri", repository + ":" + tag, "commit", commit,
                "environment", new ObjectMapper().writeValueAsString(environment))).at("/endpoint/value").asString();
        final LambdaApplication application = new LambdaApplication(floci, network, URI.create(endpoint).getHost());
        application.checkItAnswers();
        return application;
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
                throw new IllegalStateException("The function answered %d: %s%n%s".formatted(
                        response.code(), response.body().string(), this.floci.getLogs()));
            }
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public String baseUrl() {
        return "http://%s:%d%s".formatted(this.host, this.floci.apiPort(), CONTEXT_PATH);
    }

    @Override
    public String openTo(final GenericContainer<?> client) {
        //@formatter:off
        final String address = this.floci.getContainerInfo().getNetworkSettings().getNetworks().values().stream()
                .filter(attached -> this.network.getId().equals(attached.getNetworkID()))
                .findFirst().orElseThrow().getIpAddress();
        //@formatter:on
        client.withExtraHost(this.host, address);
        return "http://%s:%d%s".formatted(this.host, API_PORT, CONTEXT_PATH);
    }

}
