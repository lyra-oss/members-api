package edu.lyra.members.api.postman;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import static edu.lyra.members.api.postman.PostmanJson.object;
import static edu.lyra.members.api.postman.PostmanJson.pretty;

/**
 * What a request of the collection documents and checks about its response: the markdown of the request, the
 * responses saved as examples and the test script.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@RequiredArgsConstructor
final class PostmanResponses {

    private static final Map<Integer, String> REASONS =
            Map.of(200, "OK", 201, "Created", 204, "No Content", 400, "Bad Request", 401, "Unauthorized", 403,
                   "Forbidden", 404, "Not Found", 409, "Conflict", 422, "Unprocessable Content");

    private final OpenApiOperations operations;

    static ObjectNode script(final List<String> lines) {
        return object("type", "text/javascript", "exec", lines);
    }

    static String markdownDoc(final Operation o) {
        final List<String> lines = new ArrayList<>();
        lines.add(o.op().path("description").asString(""));
        final List<String> scopes = new ArrayList<>();
        o.op().path("security").forEach(requirement -> requirement.path("oauth2").forEach(
                scope -> scopes.add(scope.asString())));
        if(! scopes.isEmpty()) {
            lines.add("");
            lines.add("**Required scope" + (scopes.size() > 1 ? "s" : "") + ":** " +
                      scopes.stream().map(s -> "`" + s + "`").collect(Collectors.joining(", ")));
        }
        lines.add("");
        lines.add("| Status | Meaning |");
        lines.add("| --- | --- |");
        o.op().path("responses").properties().forEach(
                response -> lines.add("| " + response.getKey() + " | " + response.getValue().path("description")
                                                                                  .asString() + " |"));
        return String.join("\n", lines);
    }

    ObjectNode saved(final Operation o, final int code, final ObjectNode request) {
        final JsonNode response = o.response(code);
        final JsonNode example  = this.operations.exampleOf(response.get("content"));
        final List<ObjectNode> headers = new ArrayList<>();
        if(response.has("content")) {
            headers.add(object("key", "Content-Type", "value",
                               response.path("content").propertyNames().iterator().next()));
        }
        if(response.path("headers").has("Location")) {
            headers.add(object("key", "Location", "value",
                               "{{baseUrl}}" + o.path().split("/\\{")[0] + "/{{newId}}"));
        }
        final String reason = REASONS.getOrDefault(code, response.path("description").asString());
        //@formatter:off
        return object("name", code + " " + reason,
                      "originalRequest", request.deepCopy(),
                      "status", reason,
                      "code", code,
                      "_postman_previewlanguage", example != null ? "json" : "text",
                      "header", headers,
                      "body", example != null ? pretty(example) : "");
        //@formatter:on
    }

    static List<ObjectNode> testEvent(final Operation o, final int code, final Map<String, String> save) {
        return List.of(object("listen", "test", "script", script(testScript(o, code, save))));
    }

    private static List<String> testScript(final Operation o, final int code, final Map<String, String> save) {
        final boolean      json    = o.response(code).has("content");
        final boolean      success = String.valueOf(code).startsWith("2");
        final List<String> lines   = new ArrayList<>();
        lines.add("pm.test('Responds " + code + " " + REASONS.getOrDefault(code, "") +
                  "', () => pm.response.to.have.status(" + code + "));");
        if(code == 201) {
            lines.add("pm.test('Returns the new resource\\'s URI in Location', " +
                      "() => pm.response.to.have.header('Location'));");
        }
        if(json && success) {
            lines.add("pm.test('Returns JSON', " +
                      "() => pm.expect(pm.response.headers.get('Content-Type')).to.include('json'));");
        }
        if(json && ! success) {
            lines.add("pm.test('Returns problem details', " +
                      "() => pm.expect(pm.response.json()).to.have.property('title'));");
        }
        save.forEach((variable, field) -> lines.add(
                "pm.collectionVariables.set('" + variable + "', pm.response.json()." + field + ");"));
        return lines;
    }

}
