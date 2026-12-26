package edu.lyra.members.api.config.web;

import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Gives every request body and response model in the OpenAPI description one whole-object example, assembled from the
 * per-property {@code @Schema(example = ...)} values the records and models already declare.
 *
 * <p>This is what the generated Postman collection (and any other consumer) shows as the example body of a request or
 * a saved response. Without it, tools that only look at an object's own {@code example} - not at its properties' -
 * would fall back to placeholder or randomly generated values, making the output both uninformative and different on
 * every run. The examples are built with ordered maps and no randomness, so the exported description stays
 * byte-identical from one run to the next.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Configuration
class OpenApiExamplesConfiguration {

    @Bean
    OpenApiCustomizer schemaExamples(final ApiBasePath basePath) {
        final String baseUrl = "http://localhost" + basePath.contextPath();
        return openApi -> new SchemaExamples(baseUrl, openApi.getComponents().getSchemas()).add();
    }

}
