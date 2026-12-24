package edu.lyra.members.api.environment;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.slf4j.LoggerFactory;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.BindMode;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.output.Slf4jLogConsumer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.DockerImageName;
import tools.jackson.databind.ObjectMapper;

/**
 * The application under test, run as it is on AWS: a Lambda function behind an API Gateway HTTP API, both created by
 * the Terraform module that creates them there ({@code infra/aws/modules/api}), in
 * <a href="https://floci.io">Floci</a>, an emulator of AWS.
 */
public final class LambdaApplication
        implements DeployedApplication {

    private static final DockerImageName IMAGE        = DockerImageName.parse("floci/floci:2.7.0");
    private static final int             PORT         = 4566;
    private static final String          ALIAS        = "floci";
    private static final String          CONTEXT_PATH = "/v0";
    private static final Path            MODULE       = Path.of("infra", "aws", "modules", "api");
    // The first request starts the application, and API Gateway waits this long for it.
    private static final Duration        COLD_START   = Duration.ofSeconds(30);

    private final GenericContainer<?> floci;
    private final Network             network;
    // Floci tells the APIs it serves apart by the host name of the request, as API Gateway does.
    private final String              host;

    private LambdaApplication(final GenericContainer<?> floci, final Network network, final String host) {
        this.floci   = floci;
        this.network = network;
        this.host    = host;
    }

    /**
     * Starts Floci and deploys the application to it.
     *
     * @param network     the network PostgreSQL is reachable on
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
        final GenericContainer<?> floci = startFloci(network);
        final String endpoint = TerraformModule.apply(MODULE, network, "http://%s:%d".formatted(ALIAS, PORT), Map.of(
                "image_uri", image, "environment", new ObjectMapper().writeValueAsString(environment)), "endpoint");
        final LambdaApplication application = new LambdaApplication(floci, network, URI.create(endpoint).getHost());
        application.checkItAnswers();
        return application;
    }

    private static GenericContainer<?> startFloci(final Network network) {
        //@formatter:off
        final GenericContainer<?> floci = new GenericContainer<>(IMAGE)
                .withNetwork(network)
                .withNetworkAliases(ALIAS)
                .withExposedPorts(PORT)
                // It runs the function as a container of its own, next to PostgreSQL.
                .withFileSystemBind(DockerClientFactory.instance().getRemoteDockerUnixSocketPath(),
                                    "/var/run/docker.sock", BindMode.READ_WRITE)
                .withEnv("FLOCI_SERVICES_DOCKER_NETWORK", network.getId())
                // The function's log too.
                .withLogConsumer(new Slf4jLogConsumer(LoggerFactory.getLogger(LambdaApplication.class)))
                .waitingFor(Wait.forHttp("/_floci/health"));
        //@formatter:on
        labels().forEach(floci::withEnv);
        floci.start();
        return floci;
    }

    /** Has Floci label the function's containers as Testcontainers labels its own, to remove them after the tests. */
    private static Map<String, String> labels() {
        final Map<String, String> labels = new HashMap<>(DockerClientFactory.DEFAULT_LABELS);
        labels.put(DockerClientFactory.TESTCONTAINERS_SESSION_ID_LABEL, DockerClientFactory.SESSION_ID);
        final Map<String, String> variables = new HashMap<>();
        labels.forEach((key, value) -> {
            final String prefix = "FLOCI_DOCKER_EXTRA_LABELS_%d__".formatted(variables.size() / 2);
            variables.put(prefix + "KEY", key);
            variables.put(prefix + "VALUE", value);
        });
        return variables;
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
        return "http://%s:%d%s".formatted(this.host, this.floci.getMappedPort(PORT), CONTEXT_PATH);
    }

    @Override
    public String openTo(final GenericContainer<?> client) {
        //@formatter:off
        final String address = this.floci.getContainerInfo().getNetworkSettings().getNetworks().values().stream()
                .filter(attached -> this.network.getId().equals(attached.getNetworkID()))
                .findFirst().orElseThrow().getIpAddress();
        //@formatter:on
        client.withExtraHost(this.host, address);
        return "http://%s:%d%s".formatted(this.host, PORT, CONTEXT_PATH);
    }

}
