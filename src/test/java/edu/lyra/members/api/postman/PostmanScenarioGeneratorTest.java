package edu.lyra.members.api.postman;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
        final String create = scenarioStep(collection, "A school", 0).path("request").path("body").path("raw").asString();
        assertTrue(create.contains("\"tutor\": \"{{teacherId}}\""));
        assertTrue(create.contains("\"school\": \"{{schoolId}}\""));
    }

    @Test
    void numbersStepsAndUsesTheScenarioPersonaUnlessTheStepNamesItsOwn() {
        final ObjectNode collection = generate(PostmanTestSpec.ALL_COVERED);
        assertEquals("1. Create a school", scenarioStep(collection, "A school", 0).path("name").asString());
        assertEquals("4. Delete a school", scenarioStep(collection, "A school", 3).path("name").asString());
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
    void aStepExpectingAnotherStatusIsDocumentedWithThatResponse() {
        final JsonNode step = scenarioStep(generate(PostmanTestSpec.ALL_COVERED), "A school", 2);
        assertEquals(1, step.path("response").size());
        assertEquals("409 Conflict", step.path("response").get(0).path("name").asString());
        final String tests = step.path("event").get(0).path("script").path("exec").toString();
        assertTrue(tests.contains("Responds 409 Conflict"));
        assertTrue(tests.contains("Returns problem details"));
    }

    @Test
    void anUnknownOperationIsRejected() {
        final IllegalStateException error = assertThrows(IllegalStateException.class, () -> generate("""
                scenarios:
                  - name: S
                    description: d
                    steps:
                      - op: nope
                """));
        assertEquals("scenarios.yaml: unknown operationId \"nope\"", error.getMessage());
    }

    @Test
    void anUnknownPersonaIsRejected() {
        final IllegalStateException error = assertThrows(IllegalStateException.class, () -> generate("""
                scenarios:
                  - name: S
                    description: d
                    steps:
                      - op: schoolGet
                        as: stranger
                """));
        assertEquals("scenarios.yaml: unknown persona \"stranger\"", error.getMessage());
    }

    @Test
    void everyOperationNeedsAStepExpectingItsSuccessStatus() {
        // schoolDelete only appears expecting a 409, so it still counts as uncovered, as do the unmentioned ones.
        final IllegalStateException error = assertThrows(IllegalStateException.class, () -> generate("""
                scenarios:
                  - name: S
                    description: d
                    steps:
                      - op: schoolCreate
                      - op: schoolGet
                      - op: schoolDelete
                        expect: 409
                """));
        assertEquals("scenarios.yaml has no successful step for: schoolDelete, kidCreate", error.getMessage());
    }

    @Test
    void aMisspelledStepOptionIsRejectedInsteadOfIgnored() {
        assertThrows(RuntimeException.class, () -> Scenarios.parse("""
                scenarios:
                  - name: S
                    description: d
                    steps:
                      - op: schoolGet
                        exepct: 404
                """));
    }

}
