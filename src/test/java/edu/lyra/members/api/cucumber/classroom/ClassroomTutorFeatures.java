package edu.lyra.members.api.cucumber.classroom;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tools.jackson.databind.JsonNode;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class ClassroomTutorFeatures
        extends ClassroomFeatures {

    @When("I set teacher {string} as the classroom's tutor")
    public void setTutor(final String teacherName)
            throws Exception {
        this.scenarioContext.setResultActions(this.performSetTutor(teacherName));
    }

    private ResultActions performSetTutor(final String teacherName)
            throws Exception {
        return this.performSetTutor(teacherName, this.scenarioContext.getJwtProcessor());
    }

    private ResultActions performSetTutor(final String teacherName, final RequestPostProcessor jwtProcessor)
            throws Exception {
        final String teacherId = this.idOf("teacher:" + teacherName).toString();
        final String path      = this.classroomLocation() + "/tutor/" + teacherId;
        return this.mvc.perform(put(path).with(jwtProcessor).contextPath(this.apiBasePath.contextPath()));
    }

    @When("I request the classroom's teachers")
    public void requestClassroomTeachers()
            throws Exception {
        this.perform(get(this.classroomLocation() + "/teachers"));
    }

    @Then("the classroom's teachers include {string}")
    public void classroomTeachersInclude(final String teacherName)
            throws Exception {
        //@formatter:off
        final MockHttpServletResponse response = this.scenarioContext.getResultActions()
                .andExpect(status().isOk()).andReturn().getResponse();
        final String expectedLocation = this.scenarioContext.getLocation("teacher:" + teacherName);
        final JsonNode teachers = OBJECT_MAPPER.readTree(response.getContentAsString())
                                               .path("_embedded")
                                               .path("teachers");
        boolean found = false;
        for(final JsonNode teacher : teachers) {
            final String selfLink = teacher.path("_links")
                                           .path("self")
                                           .path("href")
                                           .asString();
            if(selfLink.endsWith(expectedLocation)) {
                found = true;
                break;
            }
        }
        //@formatter:on
        assertTrue(found, "Expected classroom's teachers to include %s".formatted(teacherName));
    }

    @Given("teacher {string} has been set as the classroom's tutor")
    public void teacherHasBeenSetAsTutor(final String teacherName)
            throws Exception {
        this.performSetTutor(teacherName, adminJwt("classrooms.update")).andExpect(status().isNoContent());
    }

}
