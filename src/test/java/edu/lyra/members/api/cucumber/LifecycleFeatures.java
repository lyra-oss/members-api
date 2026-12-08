package edu.lyra.members.api.cucumber;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.person.domain.Person;
import edu.lyra.members.api.person.domain.PersonRepository;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.JsonNode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class LifecycleFeatures
        extends AbstractResourceFeatures {

    @Autowired
    private KidRepository kidRepository;

    @Autowired
    private PersonRepository personRepository;

    @Given("kid {string} {string} has been deleted")
    public void kidHasBeenDeleted(final String name, final String surname) {
        this.kidRepository.deleteById(this.idOf("kid:" + name + " " + surname));
    }

    private UUID idOf(final String key) {
        final String location = this.scenarioContext.getLocation(key);
        return UUID.fromString(location.substring(location.lastIndexOf('/') + 1));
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

    @Then("the listing includes {string}")
    public void theListingIncludes(final String fullName)
            throws Exception {
        final List<String> names = this.listedNames();
        assertTrue(names.contains(fullName), "Expected %s among %s".formatted(fullName, names));
    }

    private List<String> listedNames()
            throws Exception {
        final String body = this.scenarioContext.getResultActions().andExpect(status().isOk()).andReturn()
                                                .getResponse().getContentAsString();
        final List<String> names = new ArrayList<>();
        OBJECT_MAPPER.readTree(body).path("_embedded").values()
                     .forEach(collection -> collection.values().forEach(item -> names.add(fullNameOf(item))));
        return names;
    }

    private static String fullNameOf(final JsonNode item) {
        return item.path("name").asString() + " " + item.path("surname").asString();
    }

    @Then("the listing does not include {string}")
    public void theListingDoesNotInclude(final String fullName)
            throws Exception {
        final List<String> names = this.listedNames();
        assertFalse(names.contains(fullName), "Did not expect %s among %s".formatted(fullName, names));
    }

    @Then("the account of {string} {string} keeps that name")
    public void theAccountKeepsThatName(final String name, final String surname) {
        final Person person = this.personRepository.findById(this.idOf("person:" + name + " " + surname)).orElseThrow();
        assertEquals(name, person.getName());
        assertEquals(surname, person.getSurname());
    }

    @Then("the response links {string} to {string}")
    public void theResponseLinks(final String relation, final String key)
            throws Exception {
        final String expected = this.scenarioContext.getLocation(key);
        final String body     = this.scenarioContext.getResultActions().andExpect(status().isOk()).andReturn()
                                                    .getResponse().getContentAsString();
        final String href     = OBJECT_MAPPER.readTree(body).path("_links").path(relation).path("href").asString();
        assertTrue(href.endsWith(expected), "Expected %s to end with %s".formatted(href, expected));
    }

    @Then("the response has no {string} link")
    public void theResponseHasNoLink(final String relation)
            throws Exception {
        final String body = this.scenarioContext.getResultActions().andExpect(status().isOk()).andReturn()
                                                .getResponse().getContentAsString();
        assertFalse(OBJECT_MAPPER.readTree(body).path("_links").has(relation), "Unexpected %s link".formatted(relation));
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

    @Then("I receive a confirmation that the roster has been successfully updated")
    public void rosterUpdated()
            throws Exception {
        this.scenarioContext.getResultActions().andExpect(status().isNoContent());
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
