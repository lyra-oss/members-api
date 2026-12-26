package edu.lyra.members.api.config.web;

import java.util.List;

import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class StandardResponsesTest
        extends StandardResponsesFixture {

    @Test
    void aPostBecomesACreatedWithItsLocationAndBody() {
        final Operation operation = this.run("create", this.withOk());
        final ApiResponse created = operation.getResponses().get("201");
        assertEquals("Created", created.getDescription());
        assertEquals("URI of the created resource", created.getHeaders().get("Location").getDescription());
        assertEquals("uri", created.getHeaders().get("Location").getSchema().getFormat());
        assertNotNull(created.getContent());
        assertNull(operation.getResponses().get("200"));
        assertNull(operation.getResponses().get("404"));
        assertNull(operation.getResponses().get("204"));
    }

    @Test
    void aPostWithoutASuccessBodyIsCreatedWithoutContent() {
        final Operation operation = this.run("create", new Operation().responses(new ApiResponses()));
        assertNull(operation.getResponses().get("201").getContent());
    }

    @Test
    void aBodilessEntityBecomesNoContentAndNotFound() {
        final Operation operation = this.run("remove", this.withOk());
        assertEquals("No Content", operation.getResponses().get("204").getDescription());
        assertNull(operation.getResponses().get("200"));
        assertEquals("No resource exists with the given id", operation.getResponses().get("404").getDescription());
    }

    @Test
    void aChangeCanMeetAnotherOneOfTheSameData() {
        final ApiResponse conflict = this.run("remove", this.withOk()).getResponses().get("409");
        assertEquals("Another request changed the same data at the same time; try again", conflict.getDescription());
        assertNotNull(conflict.getContent().get("application/problem+json"));
        assertNull(this.run("get", this.withOk()).getResponses().get("409"));
        assertNull(this.run("create", this.withOk()).getResponses().get("409"));
    }

    @Test
    void theOwnReasonForAConflictOfAChangeStays() {
        final Operation operation = this.withOk();
        operation.getResponses().addApiResponse("409", new ApiResponse().description("The parent still has kids"));
        this.run("remove", operation);
        assertEquals("The parent still has kids, or another request changed the same data at the same time",
                     operation.getResponses().get("409").getDescription());
    }

    @Test
    void anEntityWithABodyKeepsItsOkAndGainsNotFound() {
        final Operation operation = this.run("get", this.withOk());
        assertNotNull(operation.getResponses().get("200"));
        assertNotNull(operation.getResponses().get("404"));
        assertNull(operation.getResponses().get("204"));
    }

    @Test
    void aPlainReturnTypeGainsNoStatus() {
        final Operation operation = this.run("plain", this.withOk());
        assertEquals(List.of("200"), List.copyOf(operation.getResponses().keySet()));
    }

    @Test
    void aRequestBodyGainsABadRequestProblem() {
        final Operation operation = this.withOk().requestBody(new RequestBody());
        this.run("plain", operation);
        final ApiResponse bad = operation.getResponses().get("400");
        assertEquals("The request is invalid", bad.getDescription());
        assertNotNull(bad.getContent().get("application/problem+json"));
        assertNull(this.run("plain", this.withOk()).getResponses().get("400"));
    }

    @Test
    void aParameterGainsABadRequestProblem() {
        final Operation operation = this.run("plain", this.withOk().addParametersItem(new Parameter().name("size")));
        final ApiResponse bad = operation.getResponses().get("400");
        assertEquals("A parameter of the request is invalid", bad.getDescription());
        assertNotNull(bad.getContent().get("application/problem+json"));
        assertNull(this.run("plain", this.withOk().parameters(List.of())).getResponses().get("400"));
    }

    @Test
    void onlyTheParametersOfAListCanBeTooLong() {
        final ApiResponse tooLong = this.run("page", this.withOk()).getResponses().get("414");
        assertEquals("The parameters make the URI too long", tooLong.getDescription());
        assertNotNull(tooLong.getContent().get("application/problem+json"));
        assertNull(this.run("plain", this.withOk()).getResponses().get("414"));
    }

    @Test
    void aBodyIsAlsoAnsweredAsHal() {
        final Content content = this.run("plain", this.withOk()).getResponses().get("200").getContent();
        assertEquals(List.of("application/json", "application/hal+json"), List.copyOf(content.keySet()));
        assertSame(content.get("application/json"), content.get("application/hal+json"));
    }

    @Test
    void aSecuredOperationGainsUnauthorizedAndForbidden() {
        final Operation operation = this.run("plain", this.withOk().addSecurityItem(new SecurityRequirement()));
        assertEquals("The access token is missing or invalid", operation.getResponses().get("401").getDescription());
        assertEquals("The token lacks a required scope, or the caller is not allowed to act on this resource",
                     operation.getResponses().get("403").getDescription());
    }

    @Test
    void anUnsecuredOperationGainsNeither() {
        for(final Operation operation : List.of(this.withOk(), this.withOk().security(List.of()))) {
            this.run("plain", operation);
            assertNull(operation.getResponses().get("401"));
            assertNull(operation.getResponses().get("403"));
        }
    }

    @Test
    void conflictsAreDescribedAsProblems() {
        final Operation operation = this.withOk();
        operation.getResponses().addApiResponse("409", new ApiResponse().description("clash").content(new Content()
                .addMediaType("application/json", new MediaType())));
        this.run("plain", operation);
        assertNotNull(operation.getResponses().get("409").getContent().get("application/problem+json"));
    }

}
