package edu.lyra.members.api.cucumber;

import io.cucumber.java.en.Then;
import org.springframework.beans.factory.annotation.Autowired;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class CommonAssertions {

    private static final String ERROR_MESSAGE = "$.errors[?(@.property == '%s' && @.message == '%s')]";

    @Autowired
    private ScenarioContext scenarioContext;

    @Then("I receive an error stating that {string} field is incorrect because {string}")
    public void receiveErrorForField(final String expectedField, final String expectedMessage)
            throws Exception {
        this.scenarioContext.getResultActions().andExpect(status().isBadRequest())
                            .andExpect(jsonPath(ERROR_MESSAGE.formatted(expectedField, expectedMessage)).exists());
    }

    @Then("I receive a forbidden error")
    public void receiveForbiddenError()
            throws Exception {
        this.scenarioContext.getResultActions().andExpect(status().isForbidden());
    }

    @Then("I receive a not found error")
    public void receiveNotFoundError()
            throws Exception {
        this.scenarioContext.getResultActions().andExpect(status().isNotFound());
    }

    @Then("I receive a bad request error")
    public void receiveBadRequestError()
            throws Exception {
        this.scenarioContext.getResultActions().andExpect(status().isBadRequest());
    }

    @Then("I receive a conflict error")
    public void receiveConflictError()
            throws Exception {
        this.scenarioContext.getResultActions().andExpect(status().isConflict());
    }

    @Then("I receive a confirmation that the account has been successfully updated")
    @Then("I receive a confirmation that the classroom has been successfully deleted")
    @Then("I receive a confirmation that the classroom has been successfully updated")
    @Then("I receive a confirmation that the kid has been successfully bound to the parent")
    @Then("I receive a confirmation that the kid has been successfully deleted")
    @Then("I receive a confirmation that the kid has been successfully enrolled")
    @Then("I receive a confirmation that the kid has been successfully updated")
    @Then("I receive a confirmation that the parent has been successfully deleted")
    @Then("I receive a confirmation that the role has been successfully granted")
    @Then("I receive a confirmation that the role has been successfully revoked")
    @Then("I receive a confirmation that the roster has been successfully updated")
    @Then("I receive a confirmation that the school has been successfully deleted")
    @Then("I receive a confirmation that the school has been successfully updated")
    @Then("I receive a confirmation that the staff has been successfully updated")
    @Then("I receive a confirmation that the teacher has been successfully deleted")
    @Then("I receive a confirmation that the teacher account has been successfully updated")
    @Then("I receive a confirmation that the teacher has been successfully added to the classroom")
    @Then("I receive a confirmation that the tutor has been successfully set")
    public void receiveConfirmation()
            throws Exception {
        this.scenarioContext.getResultActions().andExpect(status().isNoContent());
    }

    @Then("I receive a confirmation that I have been successfully registered")
    @Then("I receive a confirmation that the classroom has been successfully created")
    @Then("I receive a confirmation that the kid has been successfully added")
    @Then("I receive a confirmation that the school has been successfully created")
    public void receiveCreationConfirmation()
            throws Exception {
        this.scenarioContext.getResultActions().andExpect(status().isCreated());
    }

    @Then("the application receives an answer")
    public void receiveAnswer()
            throws Exception {
        this.scenarioContext.getResultActions().andExpect(status().isOk());
    }

    @Then("the answer holds no e-mail address")
    public void receiveNoMailAddress()
            throws Exception {
        this.scenarioContext.getResultActions().andExpect(status().isOk())
                            .andExpect(jsonPath("$..name").exists()).andExpect(jsonPath("$..mail").doesNotExist());
    }

    @Then("I receive an unprocessable content error")
    public void receiveUnprocessableContentError()
            throws Exception {
        this.scenarioContext.getResultActions().andExpect(status().isUnprocessableContent());
    }

    @Then("I receive an error because the e-mail address is already in use")
    @Then("I receive an error because the classroom already exists")
    public void receiveAlreadyExistsError()
            throws Exception {
        this.scenarioContext.getResultActions().andExpect(status().isConflict())
                            .andExpect(jsonPath("$.type")
                                               .value("https://lyra.sagittec.com/problems/constraint-violation"));
    }

    @Then("I receive an error because the teacher does not belong to the classroom's school")
    public void receiveSchoolMismatchError()
            throws Exception {
        this.receiveUnprocessableContentError();
        this.theProblemIs("school-mismatch");
    }

    @Then("the problem is {string}")
    public void theProblemIs(final String problem)
            throws Exception {
        this.scenarioContext.getResultActions()
                            .andExpect(jsonPath("$.type").value("https://lyra.sagittec.com/problems/" + problem));
    }

}
