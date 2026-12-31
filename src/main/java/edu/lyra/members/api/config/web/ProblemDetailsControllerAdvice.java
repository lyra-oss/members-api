package edu.lyra.members.api.config.web;

import java.util.List;
import java.util.Map;

import edu.lyra.members.api.exceptions.BusinessRuleException;
import edu.lyra.members.api.exceptions.ConflictException;
import edu.lyra.members.api.exceptions.InvalidListRequestException;
import lombok.extern.slf4j.Slf4j;
import org.apache.tomcat.util.http.InvalidParameterException;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.springframework.core.convert.ConversionFailedException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import static java.util.Map.of;
import static java.util.Objects.requireNonNullElse;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;

@Slf4j
@ControllerAdvice
class ProblemDetailsControllerAdvice
        extends ResponseEntityExceptionHandler {

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ProblemDetail> handleConflictException(final ConflictException ex) {
        return this.problem(CONFLICT, ex.getProblem(), ex.getTitle(), ex.getMessage());
    }

    private ResponseEntity<ProblemDetail> problem(
            final HttpStatus status, final String problem, final String title, final @Nullable String detail
    ) {
        return ProblemDetailBuilder.forStatus(status).type("https://lyra.sagittec.com/problems/" + problem)
                                   .title(title).detail(detail).build();
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<ProblemDetail> handleBusinessRuleException(final BusinessRuleException ex) {
        return this.problem(UNPROCESSABLE_CONTENT, ex.getProblem(), ex.getTitle(), ex.getMessage());
    }

    @ExceptionHandler(InvalidListRequestException.class)
    public ResponseEntity<ProblemDetail> handleInvalidListRequestException(final InvalidListRequestException ex) {
        return this.problem(BAD_REQUEST, "invalid-parameter", "Invalid request parameter", ex.getMessage());
    }

    @ExceptionHandler(ConversionFailedException.class)
    public ResponseEntity<ProblemDetail> handleConversionFailedException(final ConversionFailedException ex) {
        return this.invalidParameter("'%s' is not a valid %s".formatted(ex.getValue(), ex.getTargetType().getType()
                                                                                        .getSimpleName()));
    }

    private ResponseEntity<ProblemDetail> invalidParameter(final String detail) {
        return this.problem(BAD_REQUEST, "invalid-parameter", "Invalid request parameter", detail);
    }

    /**
     * Tomcat reads the query string only when somebody asks for a parameter, so it can fail this late. Left to it, the
     * client's mistake is an error with its stack trace in the log.
     */
    @ExceptionHandler(InvalidParameterException.class)
    public ResponseEntity<ProblemDetail> handleInvalidParameterException() {
        return this.invalidParameter("The query string cannot be read");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            final MethodArgumentNotValidException ex,
            final @NonNull HttpHeaders headers,
            final @NonNull HttpStatusCode status,
            final @NonNull WebRequest request
    ) {
        //@formatter:off
        final List<Object> errors = ex.getBindingResult().getFieldErrors().stream()
                                       .map(this::toErrorEntry)
                                       .map(Object.class::cast)
                                       .toList();
        final ProblemDetail problemDetail = ProblemDetailBuilder.forStatus(BAD_REQUEST)
                .type("https://lyra.sagittec.com/problems/validation-error")
                .title("Validation failed")
                .errors(errors)
                .buildDetail();
        return ResponseEntity.status(BAD_REQUEST).contentType(MediaType.APPLICATION_PROBLEM_JSON)
                             .body(problemDetail);
        //@formatter:on
    }

    private Map<String, String> toErrorEntry(final FieldError fieldError) {
        //@formatter:off
        return of("entity", fieldError.getObjectName(),
                  "property", fieldError.getField(),
                  "message", requireNonNullElse(fieldError.getDefaultMessage(), "invalid"));
        //@formatter:on
    }

}
