package edu.lyra.members.api.config.web;

import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;

abstract class StandardResponsesFixture {

    private final StandardResponses customizer = new StandardResponses();

    final Operation run(final String method, final Operation operation) {
        return this.customizer.customize(operation, OpenApiHandlers.of(method));
    }

    final Operation withOk() {
        final ApiResponses responses = new ApiResponses();
        responses.addApiResponse("200", new ApiResponse().description("OK").content(new Content()
                .addMediaType("application/json", new MediaType())));
        return new Operation().responses(responses);
    }

}
