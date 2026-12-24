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

/**
 * The application under test, run as it is on AWS, in an emulator ({@link Floci}): a Lambda function behind an API
 * Gateway HTTP API, with its database in RDS and a network around both. The Terraform root that creates them there
 * creates them here, {@code infra/aws}, with the permissions it has there and in the order of a first release: the
 * registry, the image in it, and then the rest, which migrates the database before it creates the function.
 */
public final class LambdaApplication
        implements DeployedApplication {

    private static final String   CONTEXT_PATH = "/v0";
    private static final int      API_PORT     = URI.create(Floci.URL).getPort();
    private static final Path     AWS          = Path.of("infra", "aws");
    // What differs on the emulator, laid over it.
    private static final Path     AWS_ON_FLOCI = Path.of("src", "test", "resources", "floci", "aws");
    private static final Path     TRUST        = Path.of("src", "test", "resources", "floci", "trust");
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
     * @param network the network the emulator is reachable on
     * @param image   the application's image, as loaded into the local Docker daemon
     *
     * @return the application, once it answers
     */
    public static LambdaApplication deploy(final Network network, final String image) {
        final Floci floci = new Floci(network);
        floci.start();
        final String endpoint = release(network, image, commit());
        final LambdaApplication application = new LambdaApplication(floci, network, URI.create(endpoint).getHost());
        application.checkItAnswers();
        return application;
    }

    /** What {@code scripts/aws-release.sh} does for the first release, in an account that has just got its trust. */
    private static String release(final Network network, final String image, final String commit) {
        try(TerraformRoot trust = new TerraformRoot(network, Floci.URL, TRUST);
            TerraformRoot root = new TerraformRoot(network, Floci.URL, AWS, AWS_ON_FLOCI)) {
            trust.with(AWS.resolve("trust.yml")).start();
            trust.apply();
            root.withEnv("TF_VAR_commit", commit).start();
            root.apply("-target=module.registry");
            Floci.push(image, root.output("repository_url"), "sha-" + commit);
            root.apply();
            return root.output("endpoint");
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
