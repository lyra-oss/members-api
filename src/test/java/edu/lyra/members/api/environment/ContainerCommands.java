package edu.lyra.members.api.environment;

import java.io.IOException;
import java.io.UncheckedIOException;

import lombok.experimental.UtilityClass;
import org.testcontainers.containers.Container.ExecResult;
import org.testcontainers.containers.GenericContainer;

/** Runs commands in a container, and does not go on after one that failed. */
@UtilityClass
class ContainerCommands {

    /**
     * @return what the command wrote to its standard output
     */
    static String run(final GenericContainer<?> container, final String... command) {
        try {
            final ExecResult result = container.execInContainer(command);
            if(result.getExitCode() != 0) {
                throw new IllegalStateException("%s failed: %s%n%s".formatted(
                        String.join(" ", command), result.getStderr(), container.getLogs()));
            }
            return result.getStdout();
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        } catch(final InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while running " + String.join(" ", command), e);
        }
    }

}
