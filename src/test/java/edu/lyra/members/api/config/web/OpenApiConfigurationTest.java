package edu.lyra.members.api.config.web;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OpenApiConfigurationTest {

    @Test
    void theDescriptionIsOfTheMajorVersionInThePath() {
        assertThat(new OpenApiConfiguration().membersApiOpenApi(new ApiBasePath("/v7")).getInfo().getVersion())
                .isEqualTo("v7");
    }

}
