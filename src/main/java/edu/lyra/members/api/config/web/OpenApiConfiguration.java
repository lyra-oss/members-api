package edu.lyra.members.api.config.web;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springdoc.core.customizers.PropertyCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The OpenAPI description springdoc serves at {@code /v3/api-docs}, generated from the controllers and their Bean
 * Validation-annotated request records - the single source of truth the committed Postman collection and the generated
 * k6 client are both generated from, so the API is never defined twice. The security scheme is declared by
 * {@link OpenApiSecurityConfiguration}.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Configuration
class OpenApiConfiguration {

    @Bean
    OpenAPI membersApiOpenApi(final ApiBasePath basePath) {
        //@formatter:off
        return new OpenAPI().info(new Info().title("Lyra Members API")
                                             .description("Service to manage Lyra users. An application that calls" +
                                                          " on its own behalf reads one school, its own: any other" +
                                                          " is not found. A request takes only the query " +
                                                          "parameters that it describes, each one once: any other " +
                                                          "is refused")
                                             // The major version of the path, "v0".
                                             .version(basePath.contextPath().substring(1)))
                             .tags(OpenApiTags.all());
        //@formatter:on
    }

    @Bean
    OperationCustomizer uniqueOperationIds() {
        return new OperationIds();
    }

    @Bean
    OperationCustomizer standardResponses() {
        return new StandardResponses();
    }

    @Bean
    OperationCustomizer listParameters() {
        return new ListParametersDescription();
    }

    @Bean
    PropertyCustomizer texts() {
        return new TextDescription();
    }

    @Bean
    OpenApiCustomizer problemSchema() {
        return OpenApiProblems.schema();
    }

}
