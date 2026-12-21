package edu.lyra.members.api.config.web;

import java.util.Set;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.examples.Example;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenApiProblemsTest {

    private static final String PROBLEM_JSON = "application/problem+json";

    @Test
    void registersTheProblemSchema() {
        final OpenAPI openApi = new OpenAPI().components(new Components());
        OpenApiProblems.schema().customise(openApi);
        final Schema<?> problem = openApi.getComponents().getSchemas().get("Problem");
        assertEquals("RFC 9457 problem details describing why a request failed", problem.getDescription());
        assertEquals(Set.of("type", "title", "status", "detail", "timestamp", "errors"),
                     problem.getProperties().keySet());
        assertEquals("Per-field validation errors or conflict codes",
                     problem.getProperties().get("errors").getDescription());
        final ArraySchema errors = (ArraySchema) problem.getProperties().get("errors");
        assertEquals("object", errors.getItems().getType());
        assertEquals(400, problem.getProperties().get("status").getExample());
    }

    @Test
    void buildsAProblemResponseReferringToTheSchema() {
        final Example     example  = new Example().value("x");
        final ApiResponse response = OpenApiProblems.problem("bad", example);
        assertEquals("bad", response.getDescription());
        final var media = response.getContent().get(PROBLEM_JSON);
        assertEquals("#/components/schemas/Problem", media.getSchema().get$ref());
        assertEquals(example, media.getExamples().get("problem"));
    }

    @Test
    void describesConflictsAndUnprocessableResponsesAsProblems() {
        final ApiResponses responses = new ApiResponses();
        responses.addApiResponse("409", new ApiResponse().description("clash"));
        responses.addApiResponse("422", new ApiResponse().description("rule"));
        OpenApiProblems.describe(responses);
        assertTrue(example(responses, "409").contains("status=409"));
        assertTrue(example(responses, "409").contains("Conflict"));
        assertTrue(example(responses, "422").contains("status=422"));
        assertTrue(example(responses, "422").contains("Unprocessable Content"));
    }

    @Test
    void leavesAbsentResponsesAlone() {
        final ApiResponses responses = new ApiResponses();
        OpenApiProblems.describe(responses);
        assertNull(responses.get("409"));
        assertNull(responses.get("422"));
    }

    @Test
    void exposesAValidationExample() {
        assertTrue(OpenApiProblems.VALIDATION_EXAMPLE.getValue().toString().contains("Validation failed"));
    }

    private static String example(final ApiResponses responses, final String status) {
        return responses.get(status).getContent().get(PROBLEM_JSON).getExamples().get("problem").getValue().toString();
    }

}
