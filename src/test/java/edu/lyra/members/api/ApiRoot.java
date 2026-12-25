package edu.lyra.members.api;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Properties;

/** Where the versioned API is, as the build writes it: "/v" and the major version of the project. */
public final class ApiRoot {

    /** The context path, for example "/v0". */
    public static final String API_PATH = contextPath();

    /** The path without its slash, "v0": what a live version is known by. */
    public static final String MAJOR = API_PATH.substring(1);

    private ApiRoot() {}

    private static String contextPath() {
        try(InputStream application = ApiRoot.class.getResourceAsStream("/application.properties")) {
            final Properties properties = new Properties();
            properties.load(application);
            return properties.getProperty("server.servlet.context-path");
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

}
