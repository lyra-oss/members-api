package edu.lyra.members.api.config.web;

import java.util.UUID;

import edu.lyra.members.api.exceptions.InvalidListRequestException;
import edu.lyra.members.api.exceptions.UnresolvableReferenceException;
import edu.lyra.members.api.kid.exceptions.ClassroomHasKidsException;
import edu.lyra.members.api.kid.exceptions.ParentHasKidsException;
import edu.lyra.members.api.school.exceptions.SchoolHasReferencesException;
import edu.lyra.members.api.school.exceptions.SchoolMismatchException;
import edu.lyra.members.api.school.exceptions.TeacherAssignedToClassroomException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

import static java.net.URI.create;

import static org.assertj.core.api.Assertions.assertThat;

class ProblemDetailsDomainTest
        extends ProblemDetailsFixture {

    @Test
    void theApplicationsOwnExplanationsAreReturnedWhole() {
        final String explanation = "Teacher %s still tutors or teaches at least one classroom; unassign them first"
                .formatted(UUID.randomUUID());
        assertThat(bodyOf(advice.handleBusinessRuleException(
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
    void testUnresolvableReferenceErrorResponse() {
        final ResponseEntity<ProblemDetail> response = advice.handleBusinessRuleException(
                new UnresolvableReferenceException("No parent found with id " + UUID.randomUUID()));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        final ProblemDetail problemDetail = response.getBody();
        assertThat(problemDetail).isNotNull();
        assertThat(problemDetail.getType()).isEqualTo(
                create("https://lyra.sagittec.com/problems/unresolvable-reference"));
        assertThat(problemDetail.getTitle()).isEqualTo("Referenced resource does not exist");
        assertThat(problemDetail.getProperties()).containsKey("timestamp");
    }

    @Test
    void aListThatIsAskedForWronglyIsAnInvalidParameter() {
        final ProblemDetail problem = bodyOf(advice.handleInvalidListRequestException(
                new InvalidListRequestException("The list cannot be sorted by parentId")));
        assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(problem.getType()).isEqualTo(create("https://lyra.sagittec.com/problems/invalid-parameter"));
        assertThat(problem.getDetail()).isEqualTo("The list cannot be sorted by parentId");
    }

}
