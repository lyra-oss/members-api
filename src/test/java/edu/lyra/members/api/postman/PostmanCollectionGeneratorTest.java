package edu.lyra.members.api.postman;

import java.util.List;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PostmanCollectionGeneratorTest
        extends PostmanGeneratorFixture {

    @Test
    void generatesTheSameBytesEveryTime() {
        assertEquals(PostmanCollectionGenerator.print(generate(PostmanTestSpec.ALL_COVERED)),
                     PostmanCollectionGenerator.print(generate(PostmanTestSpec.ALL_COVERED)));
    }

    @Test
    void describesTheCollectionAndCarriesTheTokenScript() {
        final ObjectNode collection = generate(PostmanTestSpec.ALL_COVERED);
        assertEquals("Test API", collection.path("info").path("name").asString());
        assertTrue(collection.path("info").path("description").asString().startsWith("An API under test."));
        assertTrue(collection.path("info").path("description").asString().contains("- `schools.read` - Read schools"));
        assertEquals("pm.sendRequest();", collection.path("event").get(0).path("script").path("exec").get(1).asString());
        assertEquals("baseUrl", collection.path("variable").get(0).path("key").asString());
        assertEquals("schoolId", collection.path("variable").get(1).path("key").asString());
        assertEquals(PostmanTestSpec.SCHOOL, collection.path("variable").get(1).path("value").asString());
    }

    @Test
    void listsEveryOperationUnderItsTagInEndpoints() {
        final JsonNode endpoints = folder(generate(PostmanTestSpec.ALL_COVERED), "Endpoints");
        final JsonNode schools   = folder(endpoints, "Schools");
        // Ordered by path, then by method: /schools (POST) before /schools/{id} (GET, DELETE).
        assertEquals(List.of("Create a school", "Get a school", "Delete a school"),
                     schools.path("item").valueStream().map(item -> item.path("name").asString()).toList());
        assertEquals(1, folder(endpoints, "Kids").path("item").size());
    }

    @Test
    void savesEveryDocumentedResponseAsAnExample() {
        final JsonNode get = folder(folder(folder(generate(PostmanTestSpec.ALL_COVERED), "Endpoints"), "Schools"), "Get a school");
        assertEquals(List.of("200 OK", "404 Not Found"),
                     get.path("response").valueStream().map(r -> r.path("name").asString()).toList());
        assertEquals("json", get.path("response").get(0).path("_postman_previewlanguage").asString());
        assertEquals("text", get.path("response").get(1).path("_postman_previewlanguage").asString());
        assertTrue(get.path("response").get(0).path("body").asString().contains("\"name\": \"Lyra\""));
    }

    @Test
    void documentsTheRequiredScopesAndTheResponsesOfEachRequest() {
        final JsonNode get = folder(folder(folder(generate(PostmanTestSpec.ALL_COVERED), "Endpoints"), "Schools"), "Get a school");
        final String   doc = get.path("request").path("description").asString();
        assertTrue(doc.startsWith("Returns one school."));
        assertTrue(doc.contains("**Required scopes:** `schools.read`, `adults.read`"));
        assertTrue(doc.contains("| 404 | Not found |"));
    }

    @Test
    void buildsTheUrlFromPathVariablesAndEnabledQueryParameters() {
        final JsonNode url = folder(folder(folder(generate(PostmanTestSpec.ALL_COVERED), "Endpoints"), "Schools"), "Get a school")
                .path("request").path("url");
        assertEquals("{{baseUrl}}/schools/:id?page=0", url.path("raw").asString());
        assertEquals("{{schoolId}}", url.path("variable").get(0).path("value").asString());
        assertEquals(2, url.path("query").size());
        assertTrue(url.path("query").get(1).path("disabled").asBoolean());
        assertFalse(url.path("query").get(0).path("disabled").asBoolean());
    }

    @Test
    void referenceRequestsKeepTheExampleBodyAndTheAdminExceptWhereAnotherCallerIsNeeded() {
        final JsonNode endpoints = folder(generate(PostmanTestSpec.ALL_COVERED), "Endpoints");
        final JsonNode school    = folder(folder(endpoints, "Schools"), "Create a school").path("request");
        assertTrue(school.path("body").path("raw").asString().contains("\"tutor\": \"x\""));
        assertEquals("{{token_admin}}", school.path("auth").path("bearer").get(0).path("value").asString());
        final JsonNode kid = folder(folder(endpoints, "Kids"), "Register a kid").path("request");
        assertEquals("{{token_parent}}", kid.path("auth").path("bearer").get(0).path("value").asString());
    }

    @Test
    void printsTwoSpaceIndentedJsonWithBareEmptyContainers() {
        final String printed = PostmanJson.pretty(PostmanJson.object("a", 1, "b", List.of(), "c", PostmanJson.object(),
                                                                     "d", List.of("x")));
        assertEquals("{\n  \"a\": 1,\n  \"b\": [],\n  \"c\": {},\n  \"d\": [\n    \"x\"\n  ]\n}", printed);
    }

}
