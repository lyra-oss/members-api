package edu.lyra.members.api.cucumber.classroom;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class ClassroomTutorFeatures
        extends ClassroomFeatures {

    @When("I set teacher {string} as the classroom's tutor")
    public void setTutor(final String teacherName)
            throws Exception {
        this.scenarioContext.setResultActions(this.putTeacher("tutor", teacherName,
                                                          this.scenarioContext.getJwtProcessor()));
    }

    @When("I request the classroom's teachers")
    public void requestClassroomTeachers()
            throws Exception {
        this.perform(get(this.classroomLocation() + "/teachers"));
    }

    @Then("the classroom's teachers include {string}")
    public void classroomTeachersInclude(final String teacherName)
            throws Exception {
        final String location = this.scenarioContext.getLocation("teacher:" + teacherName);
        assertTrue(linkedTo(this.body().path("_embedded").path("teachers"), location).isPresent(),
                   "Expected classroom's teachers to include %s".formatted(teacherName));
    }

    @Given("teacher {string} has been set as the classroom's tutor")
    public void teacherHasBeenSetAsTutor(final String teacherName)
            throws Exception {
        this.putTeacher("tutor", teacherName, adminJwt("classrooms.update")).andExpect(status().isNoContent());
    }

}
