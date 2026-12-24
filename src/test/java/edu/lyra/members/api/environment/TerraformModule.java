package edu.lyra.members.api.environment;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.slf4j.LoggerFactory;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.output.OutputFrame;
import org.testcontainers.containers.output.Slf4jLogConsumer;
import org.testcontainers.containers.startupcheck.OneShotStartupCheckStrategy;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** Applies one of the Terraform modules under {@code infra/aws} to an emulator of AWS. */
final class TerraformModule {

    // The version everything under infra/ is written for.
    private static final Path     VERSION = Path.of("infra", "auth0", ".terraform-version");
    private static final Duration TIMEOUT = Duration.ofMinutes(10);
    private static final String   WORKDIR = "/module";

    private final List<Path> directories;

    /**
     * @param directories the module's directory, and any whose files are added to it for the emulator
     */
    TerraformModule(final Path... directories) {
        this.directories = List.of(directories);
    }

    /**
     * Runs Terraform in a container of its own, which takes the state with it when it ends.
     *
     * @param network   the network the emulator is reachable on
     * @param endpoint  the emulator's URL on that network
     * @param variables the module's variables
     *
     * @return the module's outputs, each an object with its {@code value}
     */
    JsonNode apply(
            final Network network,
            final String endpoint,
            final Map<String, String> variables
    ) {
        // Only the outputs go to standard output.
        final String script = "{ terraform init -no-color && terraform apply -no-color -auto-approve; } >&2 " +
                              "&& terraform output -json";
        //@formatter:off
        try(GenericContainer<?> terraform = new GenericContainer<>(image())
                .withNetwork(network)
                .withWorkingDirectory(WORKDIR)
                .withEnv(Map.of("AWS_ENDPOINT_URL", endpoint, "AWS_REGION", "eu-west-1",
                                "AWS_ACCESS_KEY_ID", "test", "AWS_SECRET_ACCESS_KEY", "test", "TF_INPUT", "false"))
                .withCreateContainerCmdModifier(command -> command.withEntrypoint("sh"))
                .withCommand("-c", script)
                .withLogConsumer(new Slf4jLogConsumer(LoggerFactory.getLogger(TerraformModule.class)))
                .withStartupCheckStrategy(new OneShotStartupCheckStrategy().withTimeout(TIMEOUT))) {
            //@formatter:on
            variables.forEach((name, value) -> terraform.withEnv("TF_VAR_" + name, value));
            this.directories.stream().flatMap(directory -> filesOf(directory).stream()).forEach(
                    file -> terraform.withCopyFileToContainer(
                            MountableFile.forHostPath(file), WORKDIR + "/" + file.getFileName()));
            terraform.start();
            return new ObjectMapper().readTree(terraform.getLogs(OutputFrame.OutputType.STDOUT));
        }
    }

    /** Not what a run of Terraform on this machine may have left there: providers are built for one platform. */
    private static List<Path> filesOf(final Path directory) {
        try(Stream<Path> files = Files.list(directory)) {
            return files.filter(file -> file.toString().matches(".*\\.(tf|yml)")).toList();
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static DockerImageName image() {
        try {
            return DockerImageName.parse("hashicorp/terraform").withTag(Files.readString(VERSION).strip());
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

}
