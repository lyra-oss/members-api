package edu.lyra.members.api.config.jpa;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import lombok.experimental.UtilityClass;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

/**
 * Starts what checks the schema when the application starts: Spring Boot's Flyway, the application's own settings and
 * {@link SchemaValidationConfiguration}, without the rest of the application.
 */
@UtilityClass
public class StartupSchemaCheck {

    /**
     * @return why the application would not start, if it would not
     */
    public static Optional<Throwable> failure(final String... properties) {
        final AtomicReference<Throwable> failure = new AtomicReference<>();
        new ApplicationContextRunner()
                .withInitializer(new ConfigDataApplicationContextInitializer())
                .withConfiguration(AutoConfigurations.of(DataSourceAutoConfiguration.class,
                                                         FlywayAutoConfiguration.class))
                .withUserConfiguration(SchemaValidationConfiguration.class)
                // The tests' own settings turn Flyway off.
                .withPropertyValues("spring.flyway.enabled=true")
                .withPropertyValues(properties)
                .run(context -> failure.set(context.getStartupFailure()));
        return Optional.ofNullable(failure.get());
    }

}
