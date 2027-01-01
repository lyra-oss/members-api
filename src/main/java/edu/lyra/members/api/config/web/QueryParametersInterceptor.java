package edu.lyra.members.api.config.web;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Refuses a request with a query parameter that it does not take, or that gives one twice. Only a list takes any: a
 * page, a size and an order, which its {@link ListParameters} must accept.
 *
 * @author Esteban Cristóbal Rodríguez
 */
class QueryParametersInterceptor
        implements HandlerInterceptor {

    @Override
    public boolean preHandle(
            final @NonNull HttpServletRequest request,
            final @NonNull HttpServletResponse response,
            final @NonNull Object handler
    ) {
        // The error page is a controller too: refusing there would hide the error behind this one.
        if(handler instanceof final HandlerMethod method && request.getDispatcherType() == DispatcherType.REQUEST) {
            final ListParameters list = ListParameters.of(method).orElse(null);
            request.getParameterMap().forEach((name, values) -> check(list, name, values));
        }
        return true;
    }

    private static void check(final @Nullable ListParameters list, final String name, final String... values) {
        if(list == null || ! ListParameters.NAMES.contains(name)) {
            throw refusal("This request takes no '%s' parameter".formatted(name));
        }
        if(values.length > 1) {
            throw refusal("'%s' can be given only once".formatted(name));
        }
        if(! list.accept(name, values[0])) {
            throw refusal("'%s' is not a valid %s".formatted(values[0], name));
        }
    }

    private static ErrorResponseException refusal(final String detail) {
        //@formatter:off
        return new ErrorResponseException(HttpStatus.BAD_REQUEST, ProblemDetailBuilder
                .forStatus(HttpStatus.BAD_REQUEST)
                .type("https://lyra.sagittec.com/problems/invalid-parameter")
                .title("Invalid request parameter")
                .detail(detail)
                .buildDetail(), null);
        //@formatter:on
    }

}
