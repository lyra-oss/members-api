package edu.lyra.members.api.config.web;

import java.util.stream.Stream;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Refuses a request for a list with a page, a size or an order that its {@link ListParameters} don't accept.
 *
 * @author Esteban Cristóbal Rodríguez
 */
class ListParametersInterceptor
        implements HandlerInterceptor {

    @Override
    public boolean preHandle(
            final @NonNull HttpServletRequest request,
            final @NonNull HttpServletResponse response,
            final @NonNull Object handler
    ) {
        if(handler instanceof final HandlerMethod method) {
            ListParameters.of(method).ifPresent(accepted -> request.getParameterMap().forEach(
                    (name, values) -> check(accepted, name, values)));
        }
        return true;
    }

    private static void check(final ListParameters accepted, final String name, final String... values) {
        Stream.of(values).filter(value -> ! accepted.accept(name, value)).findFirst().ifPresent(value -> {
            //@formatter:off
            throw new ErrorResponseException(HttpStatus.BAD_REQUEST, ProblemDetailBuilder
                    .forStatus(HttpStatus.BAD_REQUEST)
                    .type("https://lyra.sagittec.com/problems/invalid-parameter")
                    .title("Invalid request parameter")
                    .detail("'%s' is not a valid %s".formatted(value, name))
                    .buildDetail(), null);
            //@formatter:on
        });
    }

}
