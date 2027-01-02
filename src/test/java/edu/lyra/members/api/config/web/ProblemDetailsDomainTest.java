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
import org.springframework.http.ProblemDetail;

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
        final ProblemDetail problemDetail = assertProblem(
                advice.handleBusinessRuleException(new SchoolMismatchException("teacher does not belong to school")),
                HttpStatus.UNPROCESSABLE_CONTENT, "school-mismatch", "Teacher does not belong to classroom's school");
        assertThat(problemDetail.getDetail()).isEqualTo("teacher does not belong to school");
    }

    @Test
    void testParentHasKidsErrorResponse() {
        final ProblemDetail problemDetail = assertProblem(
                advice.handleConflictException(new ParentHasKidsException("parent still has 2 kid(s) linked")),
                HttpStatus.CONFLICT, "parent-has-kids", "Parent still has kids linked");
        assertThat(problemDetail.getDetail()).isEqualTo("parent still has 2 kid(s) linked");
    }

    @Test
    void testTeacherAssignedToClassroomErrorResponse() {
        final ProblemDetail problemDetail = assertProblem(
                advice.handleConflictException(
                        new TeacherAssignedToClassroomException("teacher still tutors a classroom")),
                HttpStatus.CONFLICT, "teacher-assigned-to-classroom", "Teacher is still assigned to a classroom");
        assertThat(problemDetail.getDetail()).isEqualTo("teacher still tutors a classroom");
    }

    @Test
    void testClassroomHasKidsErrorResponse() {
        final ProblemDetail problemDetail = assertProblem(
                advice.handleConflictException(
                        new ClassroomHasKidsException("classroom still has 3 kid(s) enrolled")),
                HttpStatus.CONFLICT, "classroom-has-kids", "Classroom still has kids enrolled");
        assertThat(problemDetail.getDetail()).isEqualTo("classroom still has 3 kid(s) enrolled");
    }

    @Test
    void testSchoolHasReferencesErrorResponse() {
        final ProblemDetail problemDetail = assertProblem(
                advice.handleConflictException(
                        new SchoolHasReferencesException("school still has 1 classroom(s) and 2 teacher(s) linked")),
                HttpStatus.CONFLICT, "school-has-references", "School still has classrooms or teachers linked");
        assertThat(problemDetail.getDetail()).isEqualTo("school still has 1 classroom(s) and 2 teacher(s) linked");
    }

    @Test
    void testUnresolvableReferenceErrorResponse() {
        assertProblem(
                advice.handleBusinessRuleException(
                        new UnresolvableReferenceException("No parent found with id " + UUID.randomUUID())),
                HttpStatus.UNPROCESSABLE_CONTENT, "unresolvable-reference", "Referenced resource does not exist");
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
