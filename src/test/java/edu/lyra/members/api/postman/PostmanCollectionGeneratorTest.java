package edu.lyra.members.api.postman;

import java.util.List;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PostmanCollectionGeneratorTest {

    private static final String SCHOOL = "3f6c1a52-8a0e-4d0b-9c1e-5b7a2f4d6e10";

    // A small API with two resources: one with a body-carrying create, a read and a delete, and kids, whose create
    // needs a different caller than the admin.
    private static final String SPEC = """
            {
              "info": {"title": "Test API", "description": "An API under test"},
              "tags": [{"name": "Schools", "description": "Schools"}, {"name": "Kids", "description": "Kids"}],
              "paths": {
                "/schools/{id}": {
                  "get": {"tags": ["Schools"], "summary": "Get a school", "description": "Returns one school.",
                          "operationId": "schoolGet",
                          "parameters": [{"name": "page", "in": "query", "description": "Page index",
                                          "schema": {"type": "integer", "default": 0}},
                                         {"name": "sort", "in": "query", "schema": {"type": "string"}}],
                          "responses": {"200": {"description": "OK", "content": {"*/*": {"schema":
                                          {"$ref": "#/components/schemas/SchoolModel"}}}},
                                        "404": {"description": "Not found"}},
                          "security": [{"oauth2": ["schools.read", "role:admin"]}]},
                  "delete": {"tags": ["Schools"], "summary": "Delete a school", "operationId": "schoolDelete",
                             "responses": {"204": {"description": "No Content"},
                                           "409": {"description": "Still referenced", "content":
                                             {"application/problem+json": {"schema": {"type": "object"}, "examples":
                                               {"problem": {"value": {"title": "Conflict"}}}}}}}}
                },
                "/schools": {
                  "post": {"tags": ["Schools"], "summary": "Create a school", "operationId": "schoolCreate",
                           "requestBody": {"content": {"application/json": {"schema":
                                            {"$ref": "#/components/schemas/SchoolRequest"}}}},
                           "responses": {"201": {"description": "Created", "headers": {"Location": {}},
                                           "content": {"*/*": {"schema": {"$ref": "#/components/schemas/SchoolModel"}}}}}}
                },
                "/kids": {
                  "post": {"tags": ["Kids"], "summary": "Register a kid", "operationId": "kidCreate",
                           "requestBody": {"content": {"application/json": {"schema":
                                            {"$ref": "#/components/schemas/KidRequest"}}}},
                           "responses": {"201": {"description": "Created"}}}
                }
              },
              "components": {
                "schemas": {
                  "KidRequest": {"type": "object", "example": {"name": "Pablo", "school": "%1$s"}},
                  "SchoolModel": {"type": "object", "example": {"id": "%1$s", "name": "Lyra"}},
                  "SchoolRequest": {"type": "object", "example": {"name": "Lyra", "tutor": "x", "school": "y"}}
                },
                "securitySchemes": {"oauth2": {"flows": {"password": {"scopes":
                                      {"schools.read": "Read schools", "role:admin": "Admin marker"}}}}}
              }
            }
            """.formatted(SCHOOL);

    private static final String ALL_COVERED = """
            scenarios:
              - name: A school
                description: " Tells the school story. "
                steps:
                  - op: schoolCreate
                  - op: schoolGet
                  - op: schoolDelete
                    expect: 409
                  - op: schoolDelete
              - name: A kid
                as: parent
                description: A kid story
                steps:
                  - op: kidCreate
                    body: { name: Ana, school: null, extra: 1 }
                    save: kidRef
            """;

    private static ObjectNode generate(final String scenarios) {
        return PostmanCollectionGenerator.generate(PostmanJson.MAPPER.readTree(SPEC), Scenarios.parse(scenarios),
                                                   List.of("// token", "pm.sendRequest();"));
    }

    private static JsonNode folder(final JsonNode parent, final String name) {
        for(final JsonNode item : parent.path("item")) {
            if(name.equals(item.path("name").asString())) {
                return item;
            }
        }
        throw new AssertionError("no folder " + name + " in " + parent.path("name").asString());
    }

    private static JsonNode scenarioStep(final ObjectNode collection, final String scenario, final int index) {
        return folder(collection, "Scenarios").path("item").get(0).path("name").asString().equals(scenario)
               ? folder(collection, "Scenarios").path("item").get(0).path("item").get(index)
               : folder(collection, "Scenarios").path("item").get(1).path("item").get(index);
    }

    @Test
    void generatesTheSameBytesEveryTime() {
        assertEquals(PostmanCollectionGenerator.print(generate(ALL_COVERED)),
                     PostmanCollectionGenerator.print(generate(ALL_COVERED)));
    }

    @Test
    void describesTheCollectionAndCarriesTheTokenScript() {
        final ObjectNode collection = generate(ALL_COVERED);
        assertEquals("Test API", collection.path("info").path("name").asString());
        assertTrue(collection.path("info").path("description").asString().startsWith("An API under test."));
        assertTrue(collection.path("info").path("description").asString().contains("- `schools.read` - Read schools"));
        assertEquals("pm.sendRequest();", collection.path("event").get(0).path("script").path("exec").get(1).asString());
        assertEquals("baseUrl", collection.path("variable").get(0).path("key").asString());
        assertEquals("schoolId", collection.path("variable").get(1).path("key").asString());
        assertEquals(SCHOOL, collection.path("variable").get(1).path("value").asString());
    }

    @Test
    void listsEveryOperationUnderItsTagInEndpoints() {
        final JsonNode endpoints = folder(generate(ALL_COVERED), "Endpoints");
        final JsonNode schools   = folder(endpoints, "Schools");
        // Ordered by path, then by method: /schools (POST) before /schools/{id} (GET, DELETE).
        assertEquals(List.of("Create a school", "Get a school", "Delete a school"),
                     schools.path("item").valueStream().map(item -> item.path("name").asString()).toList());
        assertEquals(1, folder(endpoints, "Kids").path("item").size());
    }

    @Test
    void savesEveryDocumentedResponseAsAnExample() {
        final JsonNode get = folder(folder(folder(generate(ALL_COVERED), "Endpoints"), "Schools"), "Get a school");
        assertEquals(List.of("200 OK", "404 Not Found"),
                     get.path("response").valueStream().map(r -> r.path("name").asString()).toList());
        assertEquals("json", get.path("response").get(0).path("_postman_previewlanguage").asString());
        assertEquals("text", get.path("response").get(1).path("_postman_previewlanguage").asString());
        assertTrue(get.path("response").get(0).path("body").asString().contains("\"name\": \"Lyra\""));
    }

    @Test
    void documentsTheRequiredScopesAndTheResponsesOfEachRequest() {
        final JsonNode get = folder(folder(folder(generate(ALL_COVERED), "Endpoints"), "Schools"), "Get a school");
        final String   doc = get.path("request").path("description").asString();
        assertTrue(doc.startsWith("Returns one school."));
        assertTrue(doc.contains("**Required scopes:** `schools.read`, `role:admin`"));
        assertTrue(doc.contains("| 404 | Not found |"));
    }

    @Test
    void buildsTheUrlFromPathVariablesAndEnabledQueryParameters() {
        final JsonNode url = folder(folder(folder(generate(ALL_COVERED), "Endpoints"), "Schools"), "Get a school")
                .path("request").path("url");
        assertEquals("{{baseUrl}}/schools/:id?page=0", url.path("raw").asString());
        assertEquals("{{schoolId}}", url.path("variable").get(0).path("value").asString());
        assertEquals(2, url.path("query").size());
        assertTrue(url.path("query").get(1).path("disabled").asBoolean());
        assertFalse(url.path("query").get(0).path("disabled").asBoolean());
    }

    @Test
    void referenceRequestsKeepTheExampleBodyAndTheAdminExceptWhereAnotherCallerIsNeeded() {
        final JsonNode endpoints = folder(generate(ALL_COVERED), "Endpoints");
        final JsonNode school    = folder(folder(endpoints, "Schools"), "Create a school").path("request");
        assertTrue(school.path("body").path("raw").asString().contains("\"tutor\": \"x\""));
        assertEquals("{{token_admin}}", school.path("auth").path("bearer").get(0).path("value").asString());
        final JsonNode kid = folder(folder(endpoints, "Kids"), "Register a kid").path("request");
        assertEquals("{{token_parent}}", kid.path("auth").path("bearer").get(0).path("value").asString());
    }

    @Test
    void scenarioRequestsPointEntityReferencesAtTheirIdVariablesAndApplyBodyOverrides() {
        final ObjectNode collection = generate(ALL_COVERED);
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
        final ObjectNode collection = generate(ALL_COVERED);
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
        final ObjectNode collection = generate(ALL_COVERED);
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
        final JsonNode step = scenarioStep(generate(ALL_COVERED), "A school", 2);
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

    @Test
    void printsTwoSpaceIndentedJsonWithBareEmptyContainers() {
        final String printed = PostmanJson.pretty(PostmanJson.object("a", 1, "b", List.of(), "c", PostmanJson.object(),
                                                                     "d", List.of("x")));
        assertEquals("{\n  \"a\": 1,\n  \"b\": [],\n  \"c\": {},\n  \"d\": [\n    \"x\"\n  ]\n}", printed);
    }

}
