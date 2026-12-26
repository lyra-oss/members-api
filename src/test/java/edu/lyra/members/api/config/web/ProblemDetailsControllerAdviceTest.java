package edu.lyra.members.api.config.web;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.apache.tomcat.util.http.InvalidParameterException;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.core.convert.ConversionFailedException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.FieldError;
import org.springframework.validation.MapBindingResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.HandlerInterceptor;

import static java.net.URI.create;
import static java.util.Objects.requireNonNull;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.core.convert.TypeDescriptor.valueOf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProblemDetailsControllerAdviceTest
        extends ProblemDetailsFixture {

    @Test
    void testConversionFailedErrorResponse() {
        //@formatter:off
        final ConversionFailedException ex = new ConversionFailedException(
                valueOf(String.class),
                valueOf(UUID.class),
                "not-a-uuid",
                new IllegalArgumentException("Invalid UUID string: not-a-uuid"));
        //@formatter:on
        final ResponseEntity<ProblemDetail> response = advice.handleConversionFailedException(ex);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        final ProblemDetail problemDetail = response.getBody();
        assertThat(problemDetail).isNotNull();
        assertThat(problemDetail.getType()).isEqualTo(create("https://lyra.sagittec.com/problems/invalid-parameter"));
        assertThat(problemDetail.getTitle()).isEqualTo("Invalid request parameter");
        assertThat(problemDetail.getDetail()).isEqualTo("'not-a-uuid' is not a valid UUID");
        assertThat(problemDetail.getProperties()).containsKey("timestamp");
    }

    @Test
    void aQueryStringThatCannotBeReadIsAProblemAndNotAnErrorOfTheServer()
            throws Exception {
        final HandlerInterceptor readsAParameter = mock(HandlerInterceptor.class);
        when(readsAParameter.preHandle(any(), any(), any())).thenThrow(new InvalidParameterException("Invalid chunk"));
        //@formatter:off
        MockMvcBuilders.standaloneSetup(new DummyController()).setControllerAdvice(advice)
                       .addInterceptors(readsAParameter).build()
                       .perform(post("/dummy"))
                       .andExpect(status().isBadRequest())
                       .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                       .andExpect(jsonPath("$.type").value("https://lyra.sagittec.com/problems/invalid-parameter"))
                       .andExpect(jsonPath("$.title").value("Invalid request parameter"))
                       .andExpect(jsonPath("$.detail").value("The query string cannot be read"));
        //@formatter:on
    }

    @Test
    void testMalformedJsonErrorResponse()
            throws Exception {
        final MockMvc mvc = MockMvcBuilders.standaloneSetup(new DummyController()).setControllerAdvice(advice).build();
        //@formatter:off
        mvc.perform(post("/dummy").contentType(MediaType.APPLICATION_JSON).content("not json"))
           .andExpect(status().isBadRequest())
           .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
        //@formatter:on
    }

    @Test
    void testMethodArgumentNotValidErrorResponse()
            throws NoSuchMethodException {
        final MapBindingResult errors = new MapBindingResult(new HashMap<>(), "parentRequest");
        errors.addError(new FieldError("parentRequest", "surname", "must not be blank"));
        final MethodParameter parameter =
                new MethodParameter(DummyController.class.getDeclaredMethod("dummy", DummyRequest.class), 0);
        final MethodArgumentNotValidException ex = new MethodArgumentNotValidException(parameter, errors);
        //@formatter:off
        final ResponseEntity<Object> response = requireNonNull(
                advice.handleMethodArgumentNotValid(ex, new HttpHeaders(), HttpStatus.BAD_REQUEST,
                                                    mock(WebRequest.class)));
        //@formatter:on
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        final ProblemDetail problemDetail = (ProblemDetail) response.getBody();
        assertThat(problemDetail).isNotNull();
        assertThat(problemDetail.getType()).isEqualTo(create("https://lyra.sagittec.com/problems/validation-error"));
        assertThat(problemDetail.getTitle()).isEqualTo("Validation failed");
        assertThat(problemDetail.getProperties()).containsKey("timestamp");
        //@formatter:off
        assertThat(problemDetail.getProperties()).containsEntry("errors",
                List.of(Map.of("entity", "parentRequest",
                               "property", "surname",
                               "message", "must not be blank")));
        //@formatter:on
    }

    @RestController
    private static class DummyController {

        @SuppressWarnings("unused")
        @PostMapping("/dummy")
        void dummy(final @RequestBody DummyRequest request) {
            // Intentionally empty: only the request binding and validation are exercised
        }

    }

    private record DummyRequest(String value) {}

}
