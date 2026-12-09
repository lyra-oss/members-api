package edu.lyra.members.api.config.web;

import java.util.List;
import java.util.Map;

import edu.lyra.members.api.exceptions.BusinessRuleException;
import edu.lyra.members.api.exceptions.ConflictException;
import edu.lyra.members.api.exceptions.UnresolvableReferenceException;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.exception.ConstraintViolationException;
import org.hibernate.exception.ConstraintViolationException.ConstraintKind;
import org.jspecify.annotations.NonNull;
import org.springframework.core.convert.ConversionFailedException;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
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

import static java.net.URI.create;
import static java.time.OffsetDateTime.now;
import static java.time.ZoneId.systemDefault;
import static java.util.Map.of;
import static java.util.Objects.requireNonNullElse;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;
import static org.springframework.http.ResponseEntity.status;

@Slf4j
@ControllerAdvice
class ProblemDetailsControllerAdvice
        extends ResponseEntityExceptionHandler {

    @ExceptionHandler(UnresolvableReferenceException.class)
    public ResponseEntity<ProblemDetail> handleUnresolvableReferenceException(
            final UnresolvableReferenceException ex
    ) {
        return this.problem(BAD_REQUEST, ex.getProblem(), ex.getTitle(), ex.getMessage());
    }

    private ResponseEntity<ProblemDetail> problem(
            final HttpStatus status, final String problem, final String title, final String detail
    ) {
        return ProblemDetailBuilder.forStatus(status).type("https://lyra.sagittec.com/problems/" + problem)
                                   .title(title).detail(detail).build();
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ProblemDetail> handleConflictException(final ConflictException ex) {
        return this.problem(CONFLICT, ex.getProblem(), ex.getTitle(), ex.getMessage());
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<ProblemDetail> handleBusinessRuleException(final BusinessRuleException ex) {
        return this.problem(UNPROCESSABLE_CONTENT, ex.getProblem(), ex.getTitle(), ex.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> handleDataIntegrityViolationException(
            final DataIntegrityViolationException ex
    ) {
        if(isDuplicate(ex)) {
            log.debug("Rejected a duplicate", ex);
            //@formatter:off
            return ProblemDetailBuilder.forStatus(CONFLICT)
                    .type("https://lyra.sagittec.com/problems/constraint-violation")
                    .title("Database constraint violation")
                    .detail("A resource with the same unique values already exists")
                    .errors(of("code", "UNIQUE_CONSTRAINT",
                               "message", "There already exists a resource with the same constraints"))
                    .build();
            //@formatter:on
        }
        log.warn("The database rejected a change", ex);
        //@formatter:off
        return ProblemDetailBuilder.forStatus(CONFLICT)
                .type("https://lyra.sagittec.com/problems/referential-integrity-violation")
                .title("Referential integrity constraint violation")
                .detail("The change conflicts with other data that refers to this resource")
                .build();
        //@formatter:on
    }

    // JPA reports a unique violation with the general exception: only Hibernate's cause tells it apart.
    private static boolean isDuplicate(final DataIntegrityViolationException ex) {
        return ex instanceof DuplicateKeyException ||
               ex.getCause() instanceof ConstraintViolationException violation &&
               violation.getKind() == ConstraintKind.UNIQUE;
    }

    /**
     * Reports that another request changed the same data first, so this one may simply be tried again.
     *
     * @param ex the optimistic or pessimistic locking failure
     *
     * @return a 409 problem
     */
    @ExceptionHandler(ConcurrencyFailureException.class)
    public ResponseEntity<ProblemDetail> handleConcurrencyFailureException(final ConcurrencyFailureException ex) {
        log.debug("Rejected a concurrent change", ex);
        return ProblemDetailBuilder.forStatus(CONFLICT)
                                   .type("https://lyra.sagittec.com/problems/concurrent-modification")
                                   .title("Concurrent modification")
                                   .detail("Another request changed the same data at the same time; try again")
                                   .build();
    }

    @ExceptionHandler(ConversionFailedException.class)
    public ResponseEntity<ProblemDetail> handleConversionFailedException(final ConversionFailedException ex) {
        return ProblemDetailBuilder.forStatus(BAD_REQUEST).type("https://lyra.sagittec.com/problems/invalid-parameter")
                                   .title("Invalid request parameter")
                                   .detail("'%s' is not a valid %s".formatted(ex.getValue(),
                                                                              ex.getTargetType().getType()
                                                                                .getSimpleName())).build();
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

    private static final class ProblemDetailBuilder {

        private final HttpStatus    status;
        private final ProblemDetail problemDetail;

        private ProblemDetailBuilder(final HttpStatus status) {
            this.status        = status;
            this.problemDetail = ProblemDetail.forStatus(status);
            this.problemDetail.setProperty("timestamp", now(systemDefault()));
        }

        private static ProblemDetailBuilder forStatus(final HttpStatus status) {
            return new ProblemDetailBuilder(status);
        }

        private ProblemDetailBuilder type(final String type) {
            this.problemDetail.setType(create(type));
            return this;
        }

        private ProblemDetailBuilder title(final String title) {
            this.problemDetail.setTitle(title);
            return this;
        }

        private ProblemDetailBuilder detail(final String detail) {
            this.problemDetail.setDetail(detail);
            return this;
        }

        private ProblemDetailBuilder errors(final Object errors) {
            this.problemDetail.setProperty("errors", errors);
            return this;
        }

        private ResponseEntity<ProblemDetail> build() {
            return status(this.status).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(this.problemDetail);
        }

        private ProblemDetail buildDetail() {
            return this.problemDetail;
        }

    }

}
