package edu.lyra.members.api.config.web.rest;

import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Answers the errors that no controller saw, such as a request that Tomcat or Spring Security's firewall refuses, as a
 * problem like any other. Spring Boot's own controller has another format.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Hidden
@Slf4j
@RestController
class UnhandledErrorController
        implements ErrorController {

    @RequestMapping("${spring.web.error.path:/error}")
    void error(final HttpServletRequest request) {
        final Object status = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        final int    code   = status instanceof final Integer given ? given : HttpStatus.NOT_FOUND.value();
        log.debug("Answering an error that no controller saw, {}", code);
        throw new ErrorResponseException(HttpStatusCode.valueOf(code));
    }

}
