package edu.lyra.members.api;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.context.config.ConfigDataEnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

import static org.assertj.core.api.Assertions.assertThat;

/** The section of application.properties that only counts on AWS. */
class AwsSettingsTest {

    private static final String STARTED = "AWS_LAMBDA_INITIALIZATION_TYPE";
    private static final String LOG     = "logging.structured.format.console";

    /** All the values that AWS documents. */
    @ParameterizedTest
    @ValueSource(strings = { "on-demand", "provisioned-concurrency", "snap-start", "lambda-managed-instances" })
    void aFunctionLogsAsJsonHoweverLambdaStartsIt(final String started) {
        assertThat(settings(Map.of(STARTED, started)).getProperty(LOG)).isEqualTo("ecs");
    }

    @Test
    void anythingElseLogsPlainText() {
        assertThat(settings(Map.of()).getProperty(LOG)).isNull();
    }

    @Test
    void aVariableOfTheFunctionWins() {
        final Map<String, Object> variables = Map.of(STARTED, "on-demand", LOG, "logstash");

        assertThat(settings(variables).getProperty(LOG)).isEqualTo("logstash");
    }

    private static ConfigurableEnvironment settings(final Map<String, Object> variables) {
        final ConfigurableEnvironment environment = new StandardEnvironment();
        environment.getPropertySources().addFirst(new MapPropertySource("variables", variables));
        ConfigDataEnvironmentPostProcessor.applyTo(environment);
        return environment;
    }

}
