package edu.lyra.members.api.cucumber;

import java.util.UUID;

import edu.lyra.members.api.kid.domain.KidRepository;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

public class LifecycleFeatures
        extends AbstractResourceFeatures {

    @Autowired
    private KidRepository kidRepository;

    @Given("kid {string} {string} has been deleted")
    public void kidHasBeenDeleted(final String name, final String surname) {
        this.kidRepository.deleteById(this.idOf("kid:" + name + " " + surname));
    }

    @Given("kid {string} {string} has been handed over to parent {string}")
    public void kidHasBeenHandedOver(final String name, final String surname, final String parentName) {
        final UUID parentId = this.idOf("parent:" + parentName);
        TestSecurityContext.runAuthenticated(
                () -> this.kidRepository.findById(this.idOf("kid:" + name + " " + surname)).map(kid -> {
                    kid.setParentId(parentId);
                    return this.kidRepository.save(kid);
                }).orElseThrow());
    }

    @Given("teacher {string} has been removed from the classroom")
    public void teacherHasBeenRemovedFromTheClassroom(final String teacherName)
            throws Exception {
        this.performAsAdmin(delete(this.scenarioContext.getLocation("classroom") + "/teachers/" +
                                   this.idOf("teacher:" + teacherName)), "classrooms.update");
    }

    @When("I delete classroom for course {int} group {string}")
    public void deleteClassroom(final int course, final String group)
            throws Exception {
        this.perform(delete(this.scenarioContext.getLocation("classroom:" + course + " " + group)));
    }

    @When("I request the teachers of school {string}")
    public void requestTeachersOfSchool(final String schoolName)
            throws Exception {
        this.perform(get(this.scenarioContext.getLocation("school:" + schoolName) + "/teachers"));
    }

    @When("I remove the tutor of the classroom")
    public void removeTheTutor()
            throws Exception {
        this.perform(delete(this.scenarioContext.getLocation("classroom") + "/tutor"));
    }

    @When("I remove teacher {string} from the classroom")
    public void removeTeacherFromTheClassroom(final String teacherName)
            throws Exception {
        this.perform(delete(this.scenarioContext.getLocation("classroom") + "/teachers/" +
                            this.idOf("teacher:" + teacherName)));
    }

    @When("I take kid {string} {string} out of the classroom")
    public void takeKidOutOfTheClassroom(final String name, final String surname)
            throws Exception {
        this.perform(delete(this.scenarioContext.getLocation("classroom") + "/kids/" +
                            this.idOf("kid:" + name + " " + surname)));
    }

    @When("I request the kids of classroom {int} {string} at school {string}")
    public void requestKidsOfClassroom(final int course, final String group, final String schoolName)
            throws Exception {
        this.perform(get(this.scenarioContext.getLocation("school:" + schoolName) + "/classrooms/" +
                         this.idOf("classroom:" + course + " " + group) + "/kids"));
    }

    @When("I request the kids of parent {string}")
    public void requestKidsOfParent(final String parentName)
            throws Exception {
        this.perform(get(this.scenarioContext.getLocation("parent:" + parentName) + "/kids"));
    }

}
