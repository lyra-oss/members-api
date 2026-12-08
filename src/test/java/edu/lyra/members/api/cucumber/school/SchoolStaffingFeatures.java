package edu.lyra.members.api.cucumber.school;

import java.util.UUID;

import edu.lyra.members.api.cucumber.AbstractResourceFeatures;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.person.domain.PersonRepository;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class SchoolStaffingFeatures
        extends AbstractResourceFeatures {

    @Autowired
    private StaffMemberRepository staffMemberRepository;

    @Autowired
    private PersonRepository personRepository;

    @Autowired
    private KidRepository kidRepository;

    @When("I assign {string} {string} to school {string}")
    public void assign(final String name, final String surname, final String schoolName)
            throws Exception {
        this.perform(put(this.staffPath(name, surname, schoolName)));
    }

    private String staffPath(final String name, final String surname, final String schoolName) {
        return this.scenarioContext.getLocation("school:" + schoolName) + "/teachers/" + this.personId(name, surname);
    }

    private UUID personId(final String name, final String surname) {
        return this.idOf("person:" + name + " " + surname);
    }

    @When("I remove {string} {string} from school {string}")
    public void remove(final String name, final String surname, final String schoolName)
            throws Exception {
        this.perform(delete(this.staffPath(name, surname, schoolName)));
    }

    @Given("{string} {string} has been assigned to school {string}")
    public void hasBeenAssigned(final String name, final String surname, final String schoolName)
            throws Exception {
        this.performAsAdmin(put(this.staffPath(name, surname, schoolName)), "teachers.update");
    }

    @Given("{string} {string} has been removed from school {string}")
    public void hasBeenRemoved(final String name, final String surname, final String schoolName)
            throws Exception {
        this.performAsAdmin(delete(this.staffPath(name, surname, schoolName)), "teachers.update");
    }

    @Given("the classroom has been deleted")
    public void theClassroomHasBeenDeleted()
            throws Exception {
        this.performAsAdmin(delete(this.scenarioContext.getLocation("classroom")), "classrooms.delete");
    }

    @Then("I receive a confirmation that the staff has been successfully updated")
    public void staffUpdated()
            throws Exception {
        this.scenarioContext.getResultActions().andExpect(status().isNoContent());
    }

    @Then("the problem is {string}")
    public void theProblemIs(final String problem)
            throws Exception {
        this.scenarioContext.getResultActions()
                            .andExpect(jsonPath("$.type").value("https://lyra.sagittec.com/problems/" + problem));
    }

    @Then("{string} {string} works at school {string}")
    public void worksAt(final String name, final String surname, final String schoolName) {
        final UUID schoolId = this.idOf("school:" + schoolName);
        assertTrue(this.staffMemberRepository.findTeacherIdsBySchoolId(schoolId)
                                             .contains(this.personId(name, surname)),
                   "Expected %s %s to work at %s".formatted(name, surname, schoolName));
    }

    @Then("{string} {string} does not work at any school")
    public void doesNotWorkAnywhere(final String name, final String surname) {
        assertFalse(this.staffMemberRepository.existsById(this.personId(name, surname)),
                    "Expected %s %s not to work at any school".formatted(name, surname));
    }

    @Then("the account of {string} {string} still exists")
    public void accountStillExists(final String name, final String surname) {
        assertTrue(this.personRepository.existsById(this.personId(name, surname)),
                   "Expected the account of %s %s to exist".formatted(name, surname));
    }

    @Then("{string} {string} still has {int} kid")
    public void stillHasKids(final String name, final String surname, final int kids) {
        assertEquals(kids, this.kidRepository.countByParentId(this.personId(name, surname)));
    }

    @Given("{string} {string} has been appointed director of school {string}")
    public void hasBeenAppointedDirector(final String name, final String surname, final String schoolName)
            throws Exception {
        this.performAsAdmin(put(this.directorPath(name, surname, schoolName)), "schools.update");
    }

    private String directorPath(final String name, final String surname, final String schoolName) {
        return this.scenarioContext.getLocation("school:" + schoolName) + "/director/" + this.personId(name, surname);
    }

    @When("I appoint {string} {string} director of school {string}")
    public void appoint(final String name, final String surname, final String schoolName)
            throws Exception {
        this.perform(put(this.directorPath(name, surname, schoolName)));
    }

    @When("I remove the director of school {string}")
    public void removeDirector(final String schoolName)
            throws Exception {
        this.perform(delete(this.scenarioContext.getLocation("school:" + schoolName) + "/director"));
    }

    @Then("I receive an unprocessable content error")
    public void unprocessableContent()
            throws Exception {
        this.scenarioContext.getResultActions().andExpect(status().isUnprocessableContent());
    }

}
