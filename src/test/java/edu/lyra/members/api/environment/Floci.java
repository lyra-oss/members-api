package edu.lyra.members.api.environment;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.model.ContainerNetwork;
import org.slf4j.LoggerFactory;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.BindMode;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.output.Slf4jLogConsumer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.ResourceReaper;

/**
 * <a href="https://floci.io">Floci</a>, an emulator of AWS. It runs the functions and the databases created in it as
 * containers of their own.
 */
final class Floci
        extends GenericContainer<Floci> {

    static final int    API_PORT = 4566;
    static final String URL      = "http://floci:" + API_PORT;

    private static final String HOST          = "floci";
    private static final int    POSTGRES_PORT = 5432;

    private Floci(final Network network) {
        super(DockerImageName.parse("floci/floci:2.7.0"));
        this.withNetwork(network);
        this.withNetworkAliases(HOST);
        this.withExposedPorts(API_PORT);
        this.withFileSystemBind(DockerClientFactory.instance().getRemoteDockerUnixSocketPath(), "/var/run/docker.sock",
                                BindMode.READ_WRITE);
        this.withEnv("FLOCI_SERVICES_DOCKER_NETWORK", network.getId());
        // As on AWS: a role can do what its policies allow, and a database is inside its VPC under the name RDS gives.
        this.withEnv("FLOCI_SERVICES_IAM_ENFORCEMENT_ENABLED", "true");
        this.withEnv("FLOCI_SERVICES_RDS_ENDPOINTS_IN_VPC", "true");
        this.withEnv("FLOCI_SERVICES_RDS_DEFAULT_POSTGRES_IMAGE", IntegrationTestEnvironment.POSTGRES_IMAGE);
        this.withEnv("FLOCI_SERVICES_ELASTICACHE_DEFAULT_IMAGE", IntegrationTestEnvironment.VALKEY_IMAGE);
        // A name for the certificate of the cache besides "localhost", which a function does not reach it under.
        this.withEnv("FLOCI_SERVICES_ELASTICACHE_CLUSTER_ANNOUNCE_HOSTNAME", HOST);
        // Repositories under "localhost", the only name for which Docker does not insist on TLS.
        this.withEnv("FLOCI_SERVICES_ECR_URI_STYLE", "path");
        // Testcontainers removes what the emulator created, networks included, when the tests end.
        this.withEnv("FLOCI_DOCKER_RESOURCE_NAMESPACE", DockerClientFactory.SESSION_ID);
        ResourceReaper.instance().registerLabelsFilterForCleanup(
                Map.of("floci_namespace", DockerClientFactory.SESSION_ID));
        // The function's log too.
        this.withLogConsumer(new Slf4jLogConsumer(LoggerFactory.getLogger(Floci.class)));
        this.waitingFor(Wait.forHttp("/_floci/health").forPort(API_PORT));
    }

    /**
     * Starts the emulator.
     *
     * @param network the network it is reachable on, at {@link #URL}
     */
    static Floci startedOn(final Network network) {
        final Floci floci = new Floci(network);
        floci.start();
        return floci;
    }

    /**
     * The application has settings that only count on AWS (application.properties). Without them it answers all the
     * same, and only its log shows it: one line of JSON per entry, where it is plain text anywhere else.
     */
    void checkTheFunctionLogsAsOnAws() {
        if(! this.getLogs().contains("] {\"@timestamp\":")) {
            throw new IllegalStateException("The function does not run with the settings for AWS: its log is no JSON");
        }
    }

    /**
     * Puts a real network in front of the APIs of the emulated API Gateway, which are told apart by the host name of
     * the request.
     *
     * @param latency what it adds to each answer
     */
    SlowedConnection toApis(final Latency latency) {
        return new SlowedConnection(this.getNetwork().getId(), "apis", HOST, API_PORT, latency);
    }

    /**
     * Puts a real network between what runs in a VPC and the database in it. Docker looks for a name among the
     * containers of a network before it asks the emulator, so this takes the place of the database.
     *
     * @param host    the name RDS gave the database
     * @param latency what it adds to each answer
     */
    SlowedConnection toDatabase(final String host, final Latency latency) {
        //@formatter:off
        // The emulator has a container with the database's address in each network the database is reachable on.
        final ContainerNetwork vpc = DockerClientFactory.instance().client().listContainersCmd()
                .withNameFilter(List.of(DockerClientFactory.SESSION_ID + "-rds-endpoint")).exec().stream()
                .flatMap(container -> container.getNetworkSettings().getNetworks().values().stream())
                .filter(attached -> ! this.getNetwork().getId().equals(attached.getNetworkID()))
                .findFirst().orElseThrow(() -> new IllegalStateException("The emulator has no database in a VPC"));
        //@formatter:on
        return new SlowedConnection(vpc.getNetworkID(), host, vpc.getIpAddress(), POSTGRES_PORT, latency);
    }

    /** The certificate of the CA that signs those of the emulated databases, as PEM. */
    String databaseCa() {
        final URI url = URI.create("http://%s:%d/_floci/ca.pem".formatted(
                this.getHost(), this.getMappedPort(API_PORT)));
        try(InputStream certificate = url.toURL().openStream()) {
            return new String(certificate.readAllBytes(), StandardCharsets.US_ASCII);
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Pushes an image to a repository of the emulated ECR, as CI does with a release.
     *
     * @param image      the image, in the local Docker daemon
     * @param repository the repository's URL
     * @param tag        the tag the image gets there
     */
    static void push(final String image, final String repository, final String tag) {
        final DockerClient docker = DockerClientFactory.instance().client();
        docker.tagImageCmd(image, repository, tag).exec();
        try {
            docker.pushImageCmd(repository).withTag(tag).start().awaitCompletion();
        } catch(final InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while pushing " + image, e);
        }
    }

}
