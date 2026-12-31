package edu.lyra.members.api.cucumber;

import java.util.UUID;

import edu.lyra.members.api.adult.application.AdultQueryService;
import edu.lyra.members.api.adult.application.TeacherQueryService;
import edu.lyra.members.api.exceptions.InvalidListRequestException;
import edu.lyra.members.api.school.application.SchoolCommand;
import edu.lyra.members.api.school.application.SchoolCommandService;
import edu.lyra.members.api.school.domain.SchoolRepository;
import io.cucumber.java.After;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import jakarta.validation.ConstraintViolationException;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;
import static edu.lyra.members.api.config.security.TestAuthentication.authenticateHolding;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Calls the services with no REST in front of them. */
public class ServiceRuleFeatures {

    @Autowired
    private TeacherQueryService teacherService;
    @Autowired
    private SchoolCommandService schoolService;
    @Autowired
    private AdultQueryService adultService;
    @Autowired
    private SchoolRepository schoolRepository;

    private @Nullable Throwable refusal;

    @When("a caller who holds no permission asks the service for the teachers")
    public void aCallerWithoutPermissionAsksForTheTeachers() {
        authenticateHolding(UUID.randomUUID());
        this.refusal = catchThrowable(() -> this.teacherService.findAll(PageRequest.of(0, 20)));
    }

    @When("an administrator asks the service to create a school named {string}")
    public void anAdministratorCreatesASchool(final String name) {
        authenticateAs(UUID.randomUUID(), "admin");
        this.refusal = catchThrowable(() -> this.schoolService.create(new SchoolCommand(name)));
    }

    @When("an administrator asks the service for {int} adults sorted by {string}")
    public void anAdministratorAsksForAdults(final int size, final String field) {
        authenticateAs(UUID.randomUUID(), "admin");
        this.refusal = catchThrowable(() -> this.adultService.findAll(PageRequest.of(0, size, Sort.by(field))));
    }

    @Then("the service refuses the caller for lack of {string}")
    public void theServiceRefusesTheCaller(final String permission) {
        assertThat(this.refusal).isInstanceOf(AccessDeniedException.class).hasMessageContaining(permission);
    }

    @Then("the service refuses the input {string}")
    public void theServiceRefusesTheInput(final String field) {
        assertThat(this.refusal).isInstanceOfSatisfying(ConstraintViolationException.class, invalid ->
                assertThat(invalid.getConstraintViolations()).isNotEmpty()
                        .allSatisfy(violation -> assertThat(violation.getPropertyPath().toString()).endsWith(field)));
    }

    @Then("the service refuses the list because {string}")
    public void theServiceRefusesTheList(final String reason) {
        assertThat(this.refusal).isInstanceOf(InvalidListRequestException.class).hasMessage(reason);
    }

    @And("there are no schools")
    public void thereAreNoSchools() {
        assertThat(this.schoolRepository.count()).isZero();
    }

    @After
    public void forgetTheCaller() {
        SecurityContextHolder.clearContext();
    }

}
