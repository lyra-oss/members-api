package edu.lyra.members.api.environment;

import com.github.dockerjava.api.command.InspectContainerResponse;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.DockerImageName;

/**
 * A connection that takes the time of a real network. On one machine there is almost none, so a request that asks the
 * database far too often looks as fast as any other. <a href="https://github.com/Shopify/toxiproxy">Toxiproxy</a>
 * stands where the client looks for the server, and passes everything on, each answer with the delay. Neither of them
 * is told, and what they encrypt stays encrypted.
 */
final class SlowedConnection
        extends GenericContainer<SlowedConnection> {

    private static final int    API_PORT = 8474;
    private static final String CLI      = "/toxiproxy-cli";
    private static final String PROXY    = "connection";

    private final String  upstream;
    private final int     port;
    private final Latency latency;

    /**
     * @param network the id of the network the client and the server are on
     * @param name    the name it gets there
     * @param server  the address of the server
     * @param port    the port of the server, and its own
     * @param latency what it adds to each answer
     */
    SlowedConnection(
            final String network,
            final String name,
            final String server,
            final int port,
            final Latency latency
    ) {
        super(DockerImageName.parse("ghcr.io/shopify/toxiproxy:2.13.0"));
        this.upstream = server + ":" + port;
        this.port     = port;
        this.latency  = latency;
        this.withNetworkMode(network);
        this.withCreateContainerCmdModifier(command -> command.withAliases(name));
        this.withExposedPorts(API_PORT, port);
        this.waitingFor(Wait.forHttp("/version").forPort(API_PORT));
    }

    @Override
    protected void containerIsStarted(final InspectContainerResponse container) {
        ContainerCommands.run(this, CLI, "create", "--listen", "0.0.0.0:" + this.port, "--upstream", this.upstream,
                              PROXY);
        // On the way back alone, so that a question and its answer take one delay.
        ContainerCommands.run(this, CLI, "toxic", "add", "--type", "latency", "--downstream",
                              "--attribute", "latency=" + this.latency.middle(),
                              "--attribute", "jitter=" + this.latency.jitter(), PROXY);
    }

    /** Its port on this machine. */
    int mappedPort() {
        return this.getMappedPort(this.port);
    }

    /** Its address, for the other containers of its network. */
    String address() {
        return this.getContainerInfo().getNetworkSettings().getNetworks().values().iterator().next().getIpAddress();
    }

    /** Fails if nobody has connected: the client found another way to the server, and no delay is on it. */
    void checkItIsUsed() {
        if(! this.getLogs().contains("Accepted client")) {
            throw new IllegalStateException("Nothing reached %s through here:%n%s".formatted(
                    this.upstream, this.getLogs()));
        }
    }

}
