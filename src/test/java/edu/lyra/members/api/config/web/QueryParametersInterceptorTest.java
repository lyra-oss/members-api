package edu.lyra.members.api.config.web;

import java.net.URI;

import jakarta.servlet.DispatcherType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.ErrorResponseException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class QueryParametersInterceptorTest {

    private final QueryParametersInterceptor interceptor = new QueryParametersInterceptor();
    private final MockHttpServletRequest     request     = new MockHttpServletRequest();

    @Test
    void aWrongValueIsRefusedAndNamed() {
        this.request.addParameter("size", "20");
        this.request.addParameter("sort", "password");
        final ErrorResponseException refusal = this.refusalOf("page");
        assertThat(refusal.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(refusal.getBody().getType()).isEqualTo(
                URI.create("https://lyra.sagittec.com/problems/invalid-parameter"));
        assertThat(refusal.getBody().getTitle()).isEqualTo("Invalid request parameter");
        assertThat(refusal.getBody().getDetail()).isEqualTo("'password' is not a valid sort");
    }

    private ErrorResponseException refusalOf(final String method) {
        return catchThrowableOfType(ErrorResponseException.class, () -> this.passes(method));
    }

    private boolean passes(final String method) {
        return this.interceptor.preHandle(this.request, new MockHttpServletResponse(), OpenApiHandlers.of(method));
    }

    @ParameterizedTest
    @CsvSource({ "page, 0, 1", "size, 20, 30", "sort, name, id" })
    void aParameterGivenTwiceIsRefused(final String name, final String first, final String second) {
        this.request.addParameter(name, first, second);
        assertThat(this.refusalOf("page").getBody().getDetail())
                .isEqualTo("'%s' can be given only once".formatted(name));
    }

    @ParameterizedTest
    @CsvSource({ "page, foo", "plain, foo", "plain, size", "get, sort", "create, foo", "remove, foo" })
    void aParameterThatTheRequestDoesNotTakeIsRefused(final String method, final String name) {
        this.request.addParameter(name, "1");
        assertThat(this.refusalOf(method).getBody().getDetail())
                .isEqualTo("This request takes no '%s' parameter".formatted(name));
    }

    @Test
    void whatTheListAcceptsPasses() {
        this.request.addParameter("page", "1");
        this.request.addParameter("size", "20");
        this.request.addParameter("sort", "name,id,desc");
        assertThat(this.passes("page")).isTrue();
    }

    @Test
    void aRequestWithoutParametersPasses() {
        assertThat(this.passes("get")).isTrue();
    }

    // The error page is a controller too: refusing there would hide the error, such as a 401, behind a 400.
    @Test
    void whatIsNotTheRequestItselfIsNotChecked() {
        this.request.addParameter("foo", "1");
        this.request.setDispatcherType(DispatcherType.ERROR);
        assertThat(this.passes("get")).isTrue();
        this.request.setDispatcherType(DispatcherType.REQUEST);
        assertThat(this.interceptor.preHandle(this.request, new MockHttpServletResponse(), "a static file")).isTrue();
    }

}
