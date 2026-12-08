package edu.lyra.members.api.config.jpa;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Pins {@code spring.jpa.open-in-view}, so that it is a deliberate setting rather than a Spring Boot default that could
 * change.
 *
 * <p>The services build their views inside their own transaction, so no layer relies on the persistence context
 * outliving them. The setting stays on until turning it off has been verified on its own.
 *
 * @author Esteban Cristóbal Rodríguez
 */
class OpenSessionInViewTest {

    private static final String PROPERTY = "spring.jpa.open-in-view";

    @Test
    void openSessionInViewIsSetExplicitly()
            throws IOException {
        final Properties properties = applicationProperties();
        final String     openInView = properties.getProperty(PROPERTY);
        assertNotNull(openInView, PROPERTY + " must be set explicitly, not left to the Spring Boot default");
        assertEquals("true", openInView, "changing this is a deliberate decision, to be verified on its own");
    }

    private static Properties applicationProperties()
            throws IOException {
        final Properties properties = new Properties();
        try(InputStream stream = OpenSessionInViewTest.class.getResourceAsStream("/application.properties")) {
            assertNotNull(stream, "application.properties is missing from the classpath");
            properties.load(stream);
        }
        return properties;
    }

}
