package edu.lyra.members.api.config.web;

import java.net.URI;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.ErrorResponseException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class ListParametersInterceptorTest {

    private final ListParametersInterceptor interceptor = new ListParametersInterceptor();
    private final MockHttpServletRequest    request     = new MockHttpServletRequest();

    @Test
    void aWrongValueIsRefusedAndNamed() {
        this.request.addParameter("size", "20");
        this.request.addParameter("sort", "name", "password");
        final ErrorResponseException refusal = catchThrowableOfType(ErrorResponseException.class,
                                                                    () -> this.passes("page"));
        assertThat(refusal.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(refusal.getBody().getType()).isEqualTo(
                URI.create("https://lyra.sagittec.com/problems/invalid-parameter"));
        assertThat(refusal.getBody().getTitle()).isEqualTo("Invalid request parameter");
        assertThat(refusal.getBody().getDetail()).isEqualTo("'password' is not a valid sort");
    }

    private boolean passes(final String method) {
        return this.interceptor.preHandle(this.request, new MockHttpServletResponse(), OpenApiHandlers.of(method));
    }

    @Test
    void whatTheListAcceptsPasses() {
        this.request.addParameter("sort", "name,desc", "id");
        assertThat(this.passes("page")).isTrue();
    }

    @Test
    void onlyListsAreChecked() {
        this.request.addParameter("sort", "password");
        assertThat(this.passes("plain")).isTrue();
        assertThat(this.interceptor.preHandle(this.request, new MockHttpServletResponse(), "a static file")).isTrue();
    }

}
