package edu.lyra.members.api.config.web;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import io.swagger.v3.oas.models.examples.Example;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import lombok.experimental.UtilityClass;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.http.HttpStatus;

/**
 * The problem-details bodies every error response of the description refers to.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@UtilityClass
class OpenApiProblems {

    /** The body a request that fails validation is answered with. */
    static final Example VALIDATION_EXAMPLE = new Example().value(validationExample());

    /** The body a request with a parameter that can't be read is answered with. */
    static final Example PARAMETER_EXAMPLE = problemExample(HttpStatus.BAD_REQUEST);

    private static final String TITLE     = "title";
    private static final String STATUS    = "status";
    private static final String TIMESTAMP = "timestamp";

    /**
     * Adds the {@code Problem} schema every error response refers to: the RFC 9457 problem details
     * {@link ProblemDetailsControllerAdvice} writes, plus the {@code timestamp} and {@code errors} it always adds.
     *
     * @return a customizer that registers the {@code Problem} schema
     */
    static OpenApiCustomizer schema() {
        final ArraySchema errors = new ArraySchema();
        errors.setDescription("Per-field validation errors or conflict codes");
        errors.setItems(new ObjectSchema().additionalProperties(new StringSchema()));
        //@formatter:off
        return openApi -> openApi.getComponents().addSchemas("Problem", new ObjectSchema()
                .description("RFC 9457 problem details describing why a request failed")
                .addProperty("type", new StringSchema().format("uri").example(
                        "https://lyra.sagittec.com/problems/validation-error"))
                .addProperty(TITLE, new StringSchema().example("Validation failed"))
                .addProperty(STATUS, new Schema<Integer>().type("integer")
                                                          .example(HttpStatus.BAD_REQUEST.value()))
                .addProperty("detail", new StringSchema().description("Human-readable explanation, when there is one"))
                .addProperty(TIMESTAMP, new StringSchema().format("date-time"))
                .addProperty("errors", errors));
        //@formatter:on
    }

    /**
     * A {@code @ApiResponse} declared on a controller method without its own content inherits the method's success
     * body type, which would document a conflict as returning, say, a classroom. What the API returns then is a
     * problem-details body instead, so that content is set here.
     */
    static void describe(final ApiResponses responses) {
        for(final HttpStatus status : List.of(HttpStatus.CONFLICT, HttpStatus.URI_TOO_LONG,
                                              HttpStatus.UNPROCESSABLE_CONTENT)) {
            final ApiResponse response = responses.get(String.valueOf(status.value()));
            if(response != null) {
                response.setContent(problem(response.getDescription(), problemExample(status)).getContent());
            }
        }
    }

    static ApiResponse problem(final String description, final Example example) {
        //@formatter:off
        final MediaType media = new MediaType().schema(new Schema<>().$ref("#/components/schemas/Problem"))
                                               .addExamples("problem", example);
        return new ApiResponse().description(description)
                                .content(new Content().addMediaType("application/problem+json", media));
        //@formatter:on
    }

    // Ordered maps (not Map.of, whose iteration order changes from one JVM run to the next): the exported description
    // has to be byte-identical on every run for the committed Postman collection to be regenerable and checkable.
    private static Example problemExample(final HttpStatus status) {
        final Map<String, Object> problem = new LinkedHashMap<>();
        problem.put("type", "about:blank");
        problem.put(TITLE, status.getReasonPhrase());
        problem.put(STATUS, status.value());
        problem.put("detail", "A human-readable explanation of what went wrong");
        problem.put(TIMESTAMP, "2026-01-15T10:30:00Z");
        return new Example().value(problem);
    }

    private static Map<String, Object> validationExample() {
        final Map<String, String> error = new LinkedHashMap<>();
        error.put("entity", "schoolRequest");
        error.put("property", "name");
        error.put("message", "must not be blank or have control characters");
        final Map<String, Object> problem = new LinkedHashMap<>();
        problem.put("type", "https://lyra.sagittec.com/problems/validation-error");
        problem.put(TITLE, "Validation failed");
        problem.put(STATUS, HttpStatus.BAD_REQUEST.value());
        problem.put(TIMESTAMP, "2026-01-15T10:30:00Z");
        problem.put("errors", List.of(error));
        return problem;
    }

}
