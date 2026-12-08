package edu.lyra.members.api.cucumber.teacher;

import java.util.UUID;

import edu.lyra.members.api.cucumber.AbstractResourceFeatures;
import edu.lyra.members.api.cucumber.TestSecurityContext;
import edu.lyra.members.api.person.domain.Person;
import edu.lyra.members.api.person.domain.PersonRepository;
import io.cucumber.java.Before;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.node.ObjectNode;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class TeacherCreationFeatures
        extends AbstractResourceFeatures {

    private final ObjectNode body = OBJECT_MAPPER.createObjectNode();

    @Autowired
    private PersonRepository personRepository;

    @Before
    public void resetBody() {
        this.body.removeAll();
    }

    @Given("the teacher's name is {string}")
    public void theTeachersNameIs(final String name) {
        this.body.put("name", name);
    }

    @Given("the teacher's name is longer than 100 characters")
    public void theTeachersNameTooLong() {
        this.body.put("name", "a".repeat(101));
    }

    @Given("the teacher's name is not provided")
    public void theTeachersNameNotProvided() {
        // Intentionally empty: the field is left unset in the request body
    }

    @Given("the teacher's name is set to null")
    public void theTeachersNameIsNull() {
        this.body.putNull("name");
    }

    @Given("the teacher's name is left blank")
    public void theTeachersNameIsBlank() {
        this.body.put("name", "");
    }

    @Given("the teacher's name contains only whitespace")
    public void theTeachersNameContainsOnlyWhitespace() {
        this.body.put("name", "   ");
    }

    @And("the teacher's surname is {string}")
    public void theTeachersSurnameIs(final String surname) {
        this.body.put("surname", surname);
    }

    @And("the teacher's surname is longer than 100 characters")
    public void theTeachersSurnameTooLong() {
        this.body.put("surname", "b".repeat(101));
    }

    @And("the teacher's surname is not provided")
    public void theTeachersSurnameNotProvided() {
        // Intentionally empty: the field is left unset in the request body
    }

    @And("the teacher's surname is set to null")
    public void theTeachersSurnameIsNull() {
        this.body.putNull("surname");
    }

    @And("the teacher's surname is left blank")
    public void theTeachersSurnameIsBlank() {
        this.body.put("surname", "");
    }

    @And("the teacher's surname contains only whitespace")
    public void theTeachersSurnameContainsOnlyWhitespace() {
        this.body.put("surname", "   ");
    }

    @And("the teacher's e-mail address is {string}")
    public void theTeachersEMailAddressIs(final String mail) {
        this.body.put("mail", mail);
    }

    @And("the teacher's e-mail address is longer than 200 characters")
    public void theTeachersEMailAddressTooLong() {
        this.body.put("mail", "c".repeat(201) + "@example.com");
    }

    @And("the teacher's e-mail address is not provided")
    public void theTeachersEMailAddressNotProvided() {
        // Intentionally empty: the field is left unset in the request body
    }

    @And("the teacher's e-mail address is set to null")
    public void theTeachersEMailAddressIsNull() {
        this.body.putNull("mail");
    }

    @And("the teacher's e-mail address is left blank")
    public void theTeachersEMailAddressIsBlank() {
        this.body.put("mail", "");
    }

    @And("the teacher's e-mail address contains only whitespace")
    public void theTeachersEMailAddressContainsOnlyWhitespace() {
        this.body.put("mail", "   ");
    }

    @And("the teacher is already registered")
    public void theTeacherIsAlreadyRegistered() {
        //@formatter:off
        final Person teacher = Person.builder().id(UUID.randomUUID())
                                     .name(this.body.get("name").asString())
                                     .surname(this.body.get("surname").asString())
                                     .mail(this.body.get("mail").asString())
                                     .teacher(true)
                                     .build();
        //@formatter:on
        TestSecurityContext.runAuthenticated(() -> this.personRepository.save(teacher));
    }

    @When("I click on \"Create teacher account\"")
    public void createTeacherAccount()
            throws Exception {
        this.performWithBody(post("/v0/teachers"), this.body);
    }

    @Then("I receive a confirmation that the teacher account has been successfully created")
    public void teacherAccountCreatedOk()
            throws Exception {
        this.scenarioContext.getResultActions().andExpect(status().isCreated());
    }

}
