package edu.lyra.members.api.config.web;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OpenApiConfigurationTest {

    @Test
    void theDescriptionSaysWhichQueryParametersARequestTakes() {
        assertThat(new OpenApiConfiguration().membersApiOpenApi(new ApiBasePath("/v7")).getInfo().getDescription())
                .contains("only the query parameters that it describes, each one once");
    }

    @Test
    void theDescriptionIsOfTheMajorVersionInThePath() {
        assertThat(new OpenApiConfiguration().membersApiOpenApi(new ApiBasePath("/v7")).getInfo().getVersion())
                .isEqualTo("v7");
    }

}
