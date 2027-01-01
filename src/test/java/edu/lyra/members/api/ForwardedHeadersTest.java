package edu.lyra.members.api;

import java.io.IOException;
import java.util.UUID;

import edu.lyra.members.api.config.security.TestClaims;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The links of an answer, with the settings of AWS, for a request as API Gateway and the Lambda Web Adapter pass it
 * on: from this machine, with the API's own name in {@code Host} and what the caller used in {@code X-Forwarded-*}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "AWS_LAMBDA_INITIALIZATION_TYPE=on-demand")
@Import(ForwardedHeadersTest.AnyToken.class)
@Tag("spring")
class ForwardedHeadersTest {

    private static final String HOST = "abc123.execute-api.eu-west-1.amazonaws.com";

    @TestConfiguration(proxyBeanMethods = false)
    static class AnyToken {

        @Bean
        JwtDecoder jwtDecoder() {
            return token -> Jwt.withTokenValue(token).header("alg", "none")
                               .claim(TestClaims.ID, UUID.randomUUID().toString()).build();
        }

    }

    @LocalServerPort
    private int port;

    private String entryPoint(final String... headers)
            throws IOException {
        final Request.Builder request = new Request.Builder()
                .url("http://localhost:" + this.port + ApiRoot.API_PATH + "/")
                .header("Authorization", "Bearer token")
                .header("Host", HOST)
                .header("X-Forwarded-For", "203.0.113.7")
                .header("X-Forwarded-Port", "443")
                .header("X-Forwarded-Proto", "https");
        for(int name = 0; name < headers.length; name += 2) {
            request.header(headers[name], headers[name + 1]);
        }
        try(var answer = new OkHttpClient().newCall(request.build()).execute()) {
            assertThat(answer.code()).isEqualTo(200);
            return answer.body().string();
        }
    }

    @Test
    void theLinksNameTheHostOfTheRequestOverHttps()
            throws IOException {
        assertThat(this.entryPoint()).contains("\"https://" + HOST + ApiRoot.API_PATH + "/");
    }

    @Test
    void aCallerCannotNameAnotherHost()
            throws IOException {
        assertThat(this.entryPoint("X-Forwarded-Host", "elsewhere.example"))
                .contains("\"https://" + HOST + ApiRoot.API_PATH + "/").doesNotContain("elsewhere.example");
    }

}
