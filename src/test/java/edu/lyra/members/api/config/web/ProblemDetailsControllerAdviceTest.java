package edu.lyra.members.api.config.web;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import edu.lyra.members.api.exceptions.UnresolvableReferenceException;
import edu.lyra.members.api.kid.exceptions.ClassroomHasKidsException;
import edu.lyra.members.api.kid.exceptions.ParentHasKidsException;
import edu.lyra.members.api.school.exceptions.SchoolHasReferencesException;
import edu.lyra.members.api.school.exceptions.SchoolMismatchException;
import edu.lyra.members.api.school.exceptions.TeacherAssignedToClassroomException;
import org.hibernate.exception.ConstraintViolationException;
import org.hibernate.exception.ConstraintViolationException.ConstraintKind;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.core.convert.ConversionFailedException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.OptimisticLockingFailureException;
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

import static java.net.URI.create;
import static java.util.Objects.requireNonNull;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.springframework.core.convert.TypeDescriptor.valueOf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProblemDetailsControllerAdviceTest {

    private final ProblemDetailsControllerAdvice advice = new ProblemDetailsControllerAdvice();

    private static final String DATABASE_MESSAGE =
            "could not execute statement [duplicate key value violates unique constraint] [insert into PERSONS]";

    @Test
    void testErrorResponse() {
        final ResponseEntity<ProblemDetail> response =
                advice.handleDataIntegrityViolationException(new DuplicateKeyException("duplicate key error"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        final ProblemDetail problemDetail = response.getBody();
        assertThat(problemDetail).isNotNull();
        assertThat(problemDetail.getType()).isEqualTo(
                create("https://lyra.sagittec.com/problems/constraint-violation"));
        assertThat(problemDetail.getTitle()).isEqualTo("Database constraint violation");
        assertThat(problemDetail.getProperties()).containsKey("errors");
        assertThat(problemDetail.getProperties()).containsKey("timestamp");
    }

    @Test
    void theDatabasesOwnMessagesAreNeverReturned() {
        // They name tables, columns and constraints, and can quote the data that collided.
        assertThat(bodyOf(advice.handleDataIntegrityViolationException(new DuplicateKeyException(DATABASE_MESSAGE)))
                           .getDetail()).isEqualTo("A resource with the same unique values already exists");
        assertThat(bodyOf(advice.handleDataIntegrityViolationException(
                new DataIntegrityViolationException(DATABASE_MESSAGE))).getDetail())
                .isEqualTo("The change conflicts with other data that refers to this resource");
    }

    @Test
    void aUniqueViolationReportedByHibernateIsADuplicate() {
        final DataIntegrityViolationException violation = new DataIntegrityViolationException(
                DATABASE_MESSAGE,
                new ConstraintViolationException(DATABASE_MESSAGE, new SQLException(), ConstraintKind.UNIQUE, "UK"));
        assertThat(bodyOf(advice.handleDataIntegrityViolationException(violation)).getType())
                .isEqualTo(create("https://lyra.sagittec.com/problems/constraint-violation"));
    }

    @Test
    void anyOtherConstraintReportedByHibernateIsNotADuplicate() {
        final DataIntegrityViolationException violation = new DataIntegrityViolationException(
                DATABASE_MESSAGE,
                new ConstraintViolationException(DATABASE_MESSAGE, new SQLException(), ConstraintKind.OTHER, "FK"));
        assertThat(bodyOf(advice.handleDataIntegrityViolationException(violation)).getType())
                .isEqualTo(create("https://lyra.sagittec.com/problems/referential-integrity-violation"));
    }

    private static ProblemDetail bodyOf(final ResponseEntity<ProblemDetail> response) {
        return requireNonNull(response.getBody());
    }

    @Test
    void aConcurrentChangeIsAConflictWorthRetrying() {
        final ResponseEntity<ProblemDetail> response =
                advice.handleConcurrencyFailureException(new OptimisticLockingFailureException(DATABASE_MESSAGE));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(bodyOf(response).getType()).isEqualTo(
                create("https://lyra.sagittec.com/problems/concurrent-modification"));
    }

    @Test
    void theApplicationsOwnExplanationsAreReturnedWhole() {
        final String explanation = "Teacher %s still tutors or teaches at least one classroom; unassign them first"
                .formatted(UUID.randomUUID());
        assertThat(bodyOf(advice.handleUnresolvableReferenceException(
                new UnresolvableReferenceException(explanation))).getDetail()).isEqualTo(explanation);
    }

    @Test
    void testSchoolMismatchErrorResponse() {
        final ResponseEntity<ProblemDetail> response =
                advice.handleBusinessRuleException(new SchoolMismatchException("teacher does not belong to school"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        final ProblemDetail problemDetail = response.getBody();
        assertThat(problemDetail).isNotNull();
        assertThat(problemDetail.getType()).isEqualTo(create("https://lyra.sagittec.com/problems/school-mismatch"));
        assertThat(problemDetail.getTitle()).isEqualTo("Teacher does not belong to classroom's school");
        assertThat(problemDetail.getDetail()).isEqualTo("teacher does not belong to school");
        assertThat(problemDetail.getProperties()).containsKey("timestamp");
    }

    @Test
    void testParentHasKidsErrorResponse() {
        final ResponseEntity<ProblemDetail> response =
                advice.handleConflictException(new ParentHasKidsException("parent still has 2 kid(s) linked"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        final ProblemDetail problemDetail = response.getBody();
        assertThat(problemDetail).isNotNull();
        assertThat(problemDetail.getType()).isEqualTo(create("https://lyra.sagittec.com/problems/parent-has-kids"));
        assertThat(problemDetail.getTitle()).isEqualTo("Parent still has kids linked");
        assertThat(problemDetail.getDetail()).isEqualTo("parent still has 2 kid(s) linked");
        assertThat(problemDetail.getProperties()).containsKey("timestamp");
    }

    @Test
    void testTeacherAssignedToClassroomErrorResponse() {
        final ResponseEntity<ProblemDetail> response = advice.handleConflictException(
                new TeacherAssignedToClassroomException("teacher still tutors a classroom"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        final ProblemDetail problemDetail = response.getBody();
        assertThat(problemDetail).isNotNull();
        assertThat(problemDetail.getType()).isEqualTo(
                create("https://lyra.sagittec.com/problems/teacher-assigned-to-classroom"));
        assertThat(problemDetail.getTitle()).isEqualTo("Teacher is still assigned to a classroom");
        assertThat(problemDetail.getDetail()).isEqualTo("teacher still tutors a classroom");
        assertThat(problemDetail.getProperties()).containsKey("timestamp");
    }

    @Test
    void testClassroomHasKidsErrorResponse() {
        final ResponseEntity<ProblemDetail> response = advice.handleConflictException(
                new ClassroomHasKidsException("classroom still has 3 kid(s) enrolled"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        final ProblemDetail problemDetail = response.getBody();
        assertThat(problemDetail).isNotNull();
        assertThat(problemDetail.getType()).isEqualTo(create("https://lyra.sagittec.com/problems/classroom-has-kids"));
        assertThat(problemDetail.getTitle()).isEqualTo("Classroom still has kids enrolled");
        assertThat(problemDetail.getDetail()).isEqualTo("classroom still has 3 kid(s) enrolled");
        assertThat(problemDetail.getProperties()).containsKey("timestamp");
    }

    @Test
    void testSchoolHasReferencesErrorResponse() {
        final ResponseEntity<ProblemDetail> response = advice.handleConflictException(
                new SchoolHasReferencesException("school still has 1 classroom(s) and 2 teacher(s) linked"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        final ProblemDetail problemDetail = response.getBody();
        assertThat(problemDetail).isNotNull();
        assertThat(problemDetail.getType()).isEqualTo(
                create("https://lyra.sagittec.com/problems/school-has-references"));
        assertThat(problemDetail.getTitle()).isEqualTo("School still has classrooms or teachers linked");
        assertThat(problemDetail.getDetail()).isEqualTo("school still has 1 classroom(s) and 2 teacher(s) linked");
        assertThat(problemDetail.getProperties()).containsKey("timestamp");
    }

    @Test
    void testDataIntegrityViolationErrorResponse() {
        final ResponseEntity<ProblemDetail> response = advice.handleDataIntegrityViolationException(
                new DataIntegrityViolationException("foreign key constraint violated"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        final ProblemDetail problemDetail = response.getBody();
        assertThat(problemDetail).isNotNull();
        assertThat(problemDetail.getType()).isEqualTo(
                create("https://lyra.sagittec.com/problems/referential-integrity-violation"));
        assertThat(problemDetail.getTitle()).isEqualTo("Referential integrity constraint violation");
        assertThat(problemDetail.getProperties()).containsKey("timestamp");
    }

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
    void testUnresolvableReferenceErrorResponse() {
        final ResponseEntity<ProblemDetail> response = advice.handleUnresolvableReferenceException(
                new UnresolvableReferenceException("No parent found with id " + UUID.randomUUID()));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        final ProblemDetail problemDetail = response.getBody();
        assertThat(problemDetail).isNotNull();
        assertThat(problemDetail.getType()).isEqualTo(
                create("https://lyra.sagittec.com/problems/unresolvable-reference"));
        assertThat(problemDetail.getTitle()).isEqualTo("Referenced resource does not exist");
        assertThat(problemDetail.getProperties()).containsKey("timestamp");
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
