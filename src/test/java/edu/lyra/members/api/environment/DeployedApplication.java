package edu.lyra.members.api.environment;

import org.testcontainers.containers.GenericContainer;

/** The application under test, wherever it runs: all that the black-box tests know of it is where to call it. */
public interface DeployedApplication {

    /**
     * The base URL the test JVM (outside Docker) can reach the API through.
     *
     * @return the URL, context path included
     */
    String baseUrl();

    /**
     * Lets a container on the environment's network (e.g. the k6 container {@code K6PerformanceSupport} runs) call the
     * API.
     *
     * @param client the container, not yet started
     *
     * @return the base URL that container can reach the API through, context path included
     */
    String openTo(GenericContainer<?> client);

    /**
     * What the application has logged so far.
     *
     * @return the log, which on Lambda is the emulator's, with the function's in it
     */
    String logs();

}
