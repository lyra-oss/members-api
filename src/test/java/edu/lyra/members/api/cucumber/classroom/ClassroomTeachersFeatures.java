package edu.lyra.members.api.cucumber.classroom;

import java.util.UUID;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class ClassroomTeachersFeatures
        extends ClassroomFeatures {

    @Given("teacher {string} has been added to the classroom")
    public void teacherHasBeenAddedToClassroom(final String teacherName)
            throws Exception {
        this.performAddTeacher(teacherName, adminJwt("classrooms.update")).andExpect(status().isNoContent());
    }

    private ResultActions performAddTeacher(final String teacherName, final RequestPostProcessor jwtProcessor)
            throws Exception {
        final String teacherId = this.idOf("teacher:" + teacherName).toString();
        final String path      = this.classroomLocation() + "/teachers/" + teacherId;
        return this.mvc.perform(put(path).with(jwtProcessor).contextPath(this.apiBasePath.contextPath()));
    }

    private ResultActions performAddTeacher(final String teacherName)
            throws Exception {
        return this.performAddTeacher(teacherName, this.scenarioContext.getJwtProcessor());
    }

    @When("I add teacher {string} to the classroom")
    public void addTeacherToClassroom(final String teacherName)
            throws Exception {
        this.scenarioContext.setResultActions(this.performAddTeacher(teacherName));
    }

    @When("I add teacher {string} to a classroom that does not exist")
    public void addTeacherToNonExistentClassroom(final String teacherName)
            throws Exception {
        final String teacherId = this.idOf("teacher:" + teacherName).toString();
        this.perform(put(replaceLastSegment(this.classroomLocation()) + "/teachers/" + teacherId));
    }

    private static String replaceLastSegment(final String location) {
        return location.substring(0, location.lastIndexOf('/') + 1) + UUID.randomUUID();
    }

}
