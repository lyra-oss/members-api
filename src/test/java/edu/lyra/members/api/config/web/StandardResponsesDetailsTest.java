package edu.lyra.members.api.config.web;

import java.util.List;

import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class StandardResponsesDetailsTest
        extends StandardResponsesFixture {

    @Test
    void tagsTheOperationWithItsResource() {
        assertEquals(List.of("Schools"), this.run("get", this.withOk()).getTags());
    }

    @Test
    void sortsTheResponsesByStatus() {
        final Operation operation = this.withOk().addSecurityItem(new SecurityRequirement());
        assertEquals(List.of("200", "400", "401", "403", "404"),
                     List.copyOf(this.run("get", operation).getResponses().keySet()));
    }

    @Test
    void givesKnownPathParametersTheirExample() {
        final Operation operation = this.withOk().addParametersItem(new Parameter().name("schoolId").in("path"));
        this.run("plain", operation);
        assertEquals(ApiExamples.SCHOOL_ID, operation.getParameters().get(0).getExample());
    }

    @Test
    void leavesOtherParametersWithoutAnExample() {
        final Operation operation = this.withOk()
                                        .addParametersItem(new Parameter().name("schoolId").in("query"))
                                        .addParametersItem(new Parameter().name("other").in("path"));
        this.run("plain", operation);
        assertNull(operation.getParameters().get(0).getExample());
        assertNull(operation.getParameters().get(1).getExample());
    }

    @Test
    void copesWithAnOperationWithoutParameters() {
        assertNull(this.run("plain", this.withOk()).getParameters());
    }

}
