package edu.lyra.members.api.environment;

import java.util.Map;

import com.github.dockerjava.api.DockerClient;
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

    static final String URL = "http://floci:4566";

    private static final int API_PORT = 4566;

    /**
     * @param network the network the emulator is reachable on, at {@link #URL}
     */
    Floci(final Network network) {
        super(DockerImageName.parse("floci/floci:2.7.0"));
        this.withNetwork(network);
        this.withNetworkAliases("floci");
        this.withExposedPorts(API_PORT);
        this.withFileSystemBind(DockerClientFactory.instance().getRemoteDockerUnixSocketPath(), "/var/run/docker.sock",
                                BindMode.READ_WRITE);
        this.withEnv("FLOCI_SERVICES_DOCKER_NETWORK", network.getId());
        // As on AWS: a role can do what its policies allow, and a database is inside its VPC under the name RDS gives.
        this.withEnv("FLOCI_SERVICES_IAM_ENFORCEMENT_ENABLED", "true");
        this.withEnv("FLOCI_SERVICES_RDS_ENDPOINTS_IN_VPC", "true");
        this.withEnv("FLOCI_SERVICES_RDS_DEFAULT_POSTGRES_IMAGE", IntegrationTestEnvironment.POSTGRES_IMAGE);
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

    int apiPort() {
        return this.getMappedPort(API_PORT);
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
