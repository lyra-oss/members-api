package edu.lyra.members.api.environment;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.slf4j.LoggerFactory;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.BindMode;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.output.Slf4jLogConsumer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.ResourceReaper;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * <a href="https://floci.io">Floci</a>, an emulator of AWS. It runs the functions and the databases created in it as
 * containers of their own.
 */
final class Floci
        extends GenericContainer<Floci> {

    static final String URL = "http://floci:4566";

    private static final int  API_PORT      = 4566;
    // Where a client outside the network reaches the first database.
    private static final int  DATABASE_PORT = 7001;

    /**
     * @param network the network the emulator is reachable on, at {@link #URL}
     */
    Floci(final Network network) {
        super(DockerImageName.parse("floci/floci:2.7.0"));
        this.withNetwork(network);
        this.withNetworkAliases("floci");
        this.withExposedPorts(API_PORT, DATABASE_PORT);
        this.withFileSystemBind(DockerClientFactory.instance().getRemoteDockerUnixSocketPath(), "/var/run/docker.sock",
                                BindMode.READ_WRITE);
        this.withEnv("FLOCI_SERVICES_DOCKER_NETWORK", network.getId());
        // As on AWS: a role can do what its policies allow, and a database is inside its VPC under the name RDS gives.
        this.withEnv("FLOCI_SERVICES_IAM_ENFORCEMENT_ENABLED", "true");
        this.withEnv("FLOCI_SERVICES_RDS_ENDPOINTS_IN_VPC", "true");
        this.withEnv("FLOCI_SERVICES_RDS_DEFAULT_POSTGRES_IMAGE", IntegrationTestEnvironment.POSTGRES_IMAGE);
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

    String databaseUrl(final String database) {
        return "jdbc:postgresql://%s:%d/%s".formatted(this.getHost(), this.getMappedPort(DATABASE_PORT), database);
    }

    /**
     * Reads a secret from Secrets Manager.
     *
     * @param arn the secret's ARN
     *
     * @return the JSON document it holds
     */
    JsonNode secret(final String arn) {
        final ObjectMapper json = new ObjectMapper();
        //@formatter:off
        final Request request = new Request.Builder()
                .url("http://%s:%d/".formatted(this.getHost(), this.apiPort()))
                .header("X-Amz-Target", "secretsmanager.GetSecretValue")
                // The emulator reads the account, the Region and the service from it, and checks no signature.
                .header("Authorization", "AWS4-HMAC-SHA256 Credential=test/20260101/eu-west-1/secretsmanager/" +
                                         "aws4_request, SignedHeaders=host, Signature=none")
                .post(RequestBody.create(json.writeValueAsString(Map.of("SecretId", arn)),
                                         MediaType.get("application/x-amz-json-1.1")))
                .build();
        //@formatter:on
        try(Response response = new OkHttpClient().newCall(request).execute()) {
            return json.readTree(json.readTree(response.body().string()).get("SecretString").asString());
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

}
