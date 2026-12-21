package edu.lyra.members.api.config.web;

import io.swagger.v3.oas.models.Operation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class OperationIdsTest {

    private final OperationIds customizer = new OperationIds();

    @Test
    void prefixesTheMethodNameWithTheControllerNameWithoutItsSuffix() {
        final Operation operation = new Operation();
        assertSame(operation, this.customizer.customize(operation, OpenApiHandlers.of("get")));
        assertEquals("schoolGet", operation.getOperationId());
    }

    @Test
    void capitalizesTheFirstLetterOfTheMethodName() {
        final Operation operation = this.customizer.customize(new Operation(), OpenApiHandlers.of("create"));
        assertEquals("schoolCreate", operation.getOperationId());
    }

}
