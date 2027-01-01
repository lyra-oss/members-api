package edu.lyra.members.api.environment;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.slf4j.LoggerFactory;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.output.Slf4jLogConsumer;
import org.testcontainers.images.builder.Transferable;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;

/** A copy of a Terraform root, in a container that applies it to an emulator of AWS. The state ends with it. */
final class TerraformRoot
        extends GenericContainer<TerraformRoot> {

    // The version everything under infra/ is written for.
    private static final Path   VERSION     = Path.of("infra", "auth0", ".terraform-version");
    private static final String WORKDIR     = "/root-module/";
    // What infra/aws/modules/platform/database-login.tf reads.
    private static final String DATABASE_CA = "modules/platform/amazon-root-ca-1.pem";
    // Terraform's output goes to the container's log, where it shows while Terraform runs.
    private static final String LOGGED      = "timeout 900 terraform \"$@\" > /proc/1/fd/1 2>&1";

    /**
     * @param floci       the emulator
     * @param directories the root's directory, and any that are laid over it for the emulator
     */
    TerraformRoot(final Floci floci, final Path... directories) {
        super(image());
        this.withNetwork(floci.getNetwork());
        this.withWorkingDirectory(WORKDIR);
        // The service's own variable too: without it, a login with a role goes to the real AWS.
        this.withEnv(Map.of("AWS_ENDPOINT_URL", Floci.URL, "AWS_ENDPOINT_URL_STS", Floci.URL, "AWS_REGION", "eu-west-1",
                            "AWS_ACCESS_KEY_ID", "test", "AWS_SECRET_ACCESS_KEY", "test", "TF_INPUT", "false",
                            "TF_CLI_ARGS", "-no-color"));
        this.withCreateContainerCmdModifier(command -> command.withEntrypoint("tail"));
        this.withCommand("-f", "/dev/null");
        this.withLogConsumer(new Slf4jLogConsumer(LoggerFactory.getLogger(TerraformRoot.class)));
        for(final Path directory : directories) {
            filesOf(directory).forEach(file -> this.withCopyFileToContainer(
                    MountableFile.forHostPath(file), WORKDIR + directory.relativize(file)));
        }
    }

    /** Applies the root in this subdirectory of the first directory, which may use modules beside it. */
    TerraformRoot in(final String root) {
        return this.withWorkingDirectory(WORKDIR + root + "/");
    }

    /** Puts the file in the directory that Terraform runs in. */
    TerraformRoot with(final Path file) {
        return this.withCopyFileToContainer(
                MountableFile.forHostPath(file), this.getWorkingDirectory() + file.getFileName());
    }

    /**
     * Puts a CA in the place of the one that signs the certificates of Amazon's databases.
     *
     * @param certificate the certificate of the CA, as PEM
     */
    TerraformRoot trusting(final String certificate) {
        return this.withCopyToContainer(Transferable.of(certificate), WORKDIR + DATABASE_CA);
    }

    /** Not what a run of Terraform on this machine may have left there: providers are built for one platform. */
    private static List<Path> filesOf(final Path directory) {
        try(Stream<Path> files = Files.walk(directory)) {
            return files.filter(file -> file.toString().matches(".*\\.(tf|yml|pem|lock\\.hcl)"))
                        .filter(file -> ! file.toString().contains(".terraform/")).toList();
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

    /**
     * Makes the emulator what the root describes.
     *
     * @param arguments what to add to the command
     */
    void apply(final String... arguments) {
        ContainerCommands.run(this, "sh", "-c", LOGGED, "sh", "init");
        ContainerCommands.run(this, Stream.concat(Stream.of("sh", "-c", LOGGED, "sh", "apply", "-auto-approve"),
                                Stream.of(arguments)).toArray(String[]::new));
    }

    String output(final String name) {
        return ContainerCommands.run(this, "terraform", "output", "-raw", name);
    }

}
