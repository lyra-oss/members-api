package edu.lyra.members.api.cucumber.classroom;

import java.util.UUID;

import edu.lyra.members.api.school.domain.ClassroomRepository;
import io.cucumber.java.Before;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.node.ObjectNode;

import static edu.lyra.members.api.ApiRoot.API_PATH;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

public class ClassroomCreationFeatures
        extends ClassroomFeatures {

    @Autowired
    private ClassroomRepository classroomRepository;

    @Before(order = 0)
    public void cleanClassrooms() {
        this.classroomRepository.deleteAll();
    }

    @When("I create a classroom for course {int} group {string} at school {string} with tutor {string}")
    public void createClassroomWithTutor(
            final int course,
            final String group,
            final String schoolName,
            final String teacherName
    )
            throws Exception {
        //@formatter:off
        final ObjectNode body = OBJECT_MAPPER.createObjectNode();
        body.put("course", course);
        body.put("group", group);
        body.put("school", this.idOf("school:" + schoolName).toString());
        body.put("tutor", this.idOf("teacher:" + teacherName).toString());
        this.performWithBody(post(API_PATH + "/classrooms"), body);
        //@formatter:on
    }

    @When("I create a classroom for course {int} group {string} at school {string}")
    public void createClassroom(final int course, final String group, final String schoolName)
            throws Exception {
        //@formatter:off
        final ObjectNode body = OBJECT_MAPPER.createObjectNode();
        body.put("course", course);
        body.put("group", group);
        body.put("school", this.idOf("school:" + schoolName).toString());
        this.performWithBody(post(API_PATH + "/classrooms"), body);
        //@formatter:on
    }

    @When("I update the classroom's course to {int} and group to {string}")
    public void updateClassroom(final int course, final String group)
            throws Exception {
        final ObjectNode body = OBJECT_MAPPER.createObjectNode();
        body.put("course", course);
        body.put("group", group);
        this.performWithBody(patch(this.classroomLocation()), body);
    }

    @When("I update a classroom that does not exist")
    public void updateNonExistentClassroom()
            throws Exception {
        final ObjectNode body = OBJECT_MAPPER.createObjectNode();
        body.put("course", 4);
        body.put("group", "B");
        this.performWithBody(patch(API_PATH + "/classrooms/" + UUID.randomUUID()), body);
    }

    @When("I enroll kid {string} {string} in the classroom")
    public void enrollKidInClassroom(final String name, final String surname)
            throws Exception {
        final String kidId = this.idOf("kid:" + name + " " + surname).toString();
        this.perform(put(this.classroomLocation() + "/kids/" + kidId));
    }

}
