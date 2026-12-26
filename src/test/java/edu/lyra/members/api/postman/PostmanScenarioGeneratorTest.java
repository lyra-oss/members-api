package edu.lyra.members.api.postman;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PostmanScenarioGeneratorTest
        extends PostmanGeneratorFixture {

    @Test
    void scenarioRequestsPointEntityReferencesAtTheirIdVariablesAndApplyBodyOverrides() {
        final ObjectNode collection = generate(PostmanTestSpec.ALL_COVERED);
        final String     body       = scenarioStep(collection, "A kid", 0).path("request").path("body").path("raw")
                                                                          .asString();
        // "school" was nulled by the step (left out), "extra" was added, "name" replaced.
        assertEquals("{\n  \"name\": \"Ana\",\n  \"extra\": 1\n}", body);
        final String create = scenarioStep(collection, "A school", 0).path("request").path("body").path("raw")
                                                                     .asString();
        assertTrue(create.contains("\"tutor\": \"{{teacherId}}\""));
        assertTrue(create.contains("\"school\": \"{{schoolId}}\""));
    }

    @Test
    void keepsTheStepsInOrderAndUsesTheScenarioPersonaUnlessTheStepNamesItsOwn() {
        final ObjectNode collection = generate(PostmanTestSpec.ALL_COVERED);
        assertEquals("Create a school", scenarioStep(collection, "A school", 0).path("name").asString());
        assertEquals("Delete a school in use", scenarioStep(collection, "A school", 2).path("name").asString());
        assertEquals("Delete a school", scenarioStep(collection, "A school", 3).path("name").asString());
        assertEquals("{{token_parent}}", scenarioStep(collection, "A kid", 0).path("request").path("auth")
                                                                            .path("bearer").get(0).path("value")
                                                                            .asString());
        assertEquals("A school", folder(collection, "Scenarios").path("item").get(0).path("name").asString());
        assertEquals("Tells the school story.", folder(collection, "Scenarios").path("item").get(0)
                                                                              .path("description").asString());
    }

    @Test
    void aCreatedEntitySavesItsIdUnderItsEntityVariableUnlessTheStepNamesOne() {
        final ObjectNode collection = generate(PostmanTestSpec.ALL_COVERED);
        final String     created    = scenarioStep(collection, "A school", 0).path("event").get(0).path("script")
                                                                              .path("exec").toString();
        assertTrue(created.contains("pm.collectionVariables.set('schoolId', pm.response.json().id);"));
        assertTrue(created.contains("Responds 201 Created"));
        final String kid = scenarioStep(collection, "A kid", 0).path("event").get(0).path("script").path("exec")
                                                              .toString();
        assertTrue(kid.contains("pm.collectionVariables.set('kidRef', pm.response.json().id);"));
    }

    @Test
    void aStepCanGiveQueryParameters() {
        final String   scenarios = PostmanTestSpec.ALL_COVERED.replace("- op: schoolGet", """
                - op: schoolGet
                        params: { page: "2", sort: "name,desc" }""");
        final JsonNode url       = scenarioStep(generate(scenarios), "A school", 1).path("request").path("url");
        assertEquals("{{baseUrl}}/schools/:id?page=2&sort=name,desc", url.path("raw").asString());
        assertFalse(url.path("query").get(1).path("disabled").asBoolean());
    }

    @Test
    void aStepExpectingAnotherStatusIsDocumentedWithThatResponse() {
        final JsonNode step = scenarioStep(generate(PostmanTestSpec.ALL_COVERED), "A school", 2);
        assertEquals(1, step.path("response").size());
        assertEquals("409 Conflict", step.path("response").get(0).path("name").asString());
        final String tests = step.path("event").get(0).path("script").path("exec").toString();
        assertTrue(tests.contains("Responds 409 Conflict"));
        assertTrue(tests.contains("Returns problem details"));
    }

}
