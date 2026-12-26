package edu.lyra.members.api.postman;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import lombok.RequiredArgsConstructor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import static edu.lyra.members.api.postman.PostmanJson.object;
import static edu.lyra.members.api.postman.PostmanJson.pretty;

/**
 * Builds the Postman request of an operation: its URL with the path variables and query parameters, its headers, its
 * body and its authorization.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@RequiredArgsConstructor
final class PostmanRequests {

    // A request body's reference to another entity -> the variable holding that entity's id.
    private static final Map<String, String> BODY_REFERENCES =
            Map.of("school", "schoolId", "tutor", "teacherId", "parent", "parentId", "classroom", "classroomId");

    private static final Pattern PATH_PARAMETER = Pattern.compile("^\\{(\\w+)}$");

    private final OpenApiOperations operations;

    private static ObjectNode bearer(final String persona) {
        return object("type", "bearer", "bearer",
                      List.of(object("key", "token", "value", "{{token_" + persona + "}}", "type", "string")));
    }

    ObjectNode build(
            final Operation o,
            final String persona,
            final Map<String, String> params,
            final JsonNode bodyOverride,
            final boolean scenario
    ) {
        final List<ObjectNode> variables = new ArrayList<>();
        final List<String>     segments  = new ArrayList<>();
        for(final String segment : o.path().split("/")) {
            if(segment.isEmpty()) {
                continue;
            }
            final Matcher match = PATH_PARAMETER.matcher(segment);
            if(match.matches()) {
                variables.add(object("key", match.group(1), "value", pathVariable(o, match.group(1), params)));
                segments.add(":" + match.group(1));
            } else {
                segments.add(segment);
            }
        }
        final List<ObjectNode> query    = new ArrayList<>();
        final List<String>     queryRaw = new ArrayList<>();
        for(final JsonNode parameter : o.op().path("parameters")) {
            if(! "query".equals(parameter.path("in").asString())) {
                continue;
            }
            final String   name     = parameter.path("name").asString();
            final JsonNode fallback = parameter.path("schema").get("default");
            final boolean  given    = params != null && params.containsKey(name);
            final boolean  disabled = "sort".equals(name) && ! given;
            final String   value;
            if(given) {
                value = params.get(name);
            } else {
                value = fallback != null ? fallback.asString() : "";
            }
            query.add(object("key", name, "value", value, "description",
                             parameter.has("description") ? parameter.path("description").asString() : null,
                             "disabled", disabled));
            if(! disabled) {
                queryRaw.add(name + "=" + value);
            }
        }
        final String raw = "{{baseUrl}}/" + String.join("/", segments) +
                           (queryRaw.isEmpty() ? "" : "?" + String.join("&", queryRaw));
        final List<ObjectNode> headers = new ArrayList<>();
        headers.add(object("key", "Accept", "value", "application/json"));
        final JsonNode bodySchema = o.op().path("requestBody").path("content").path("application/json").get("schema");
        ObjectNode body = null;
        if(bodySchema != null) {
            headers.add(object("key", "Content-Type", "value", "application/json"));
            body = object("mode", "raw", "raw", pretty(this.bodyExample(bodySchema, bodyOverride, scenario)),
                          "options", object("raw", object("language", "json")));
        }
        //@formatter:off
        return object(
                "method", o.method().toUpperCase(),
                "header", headers,
                "url", object("raw", raw, "host", List.of("{{baseUrl}}"), "path", segments, "query", query,
                              "variable", variables),
                "description", PostmanResponses.markdownDoc(o),
                "body", body,
                // Set on every request rather than once on the collection: the Postman CLI invents a random id for
                // a collection-level auth block, which would make the generated files differ from run to run.
                "auth", bearer(persona));
        //@formatter:on
    }

    private static String pathVariable(final Operation o, final String name, final Map<String, String> overrides) {
        if(overrides != null && overrides.containsKey(name)) {
            return overrides.get(name);
        }
        final String entity = "id".equals(name) ? o.entity() : name.replaceFirst("Id$", "");
        return "{{" + entity + "Id}}";
    }

    // The request body's example, with the fields naming another entity pointing at that entity's id variable (in a
    // scenario) and the scenario step's own overrides applied. A null override removes the field (e.g. an optional
    // reference a scenario does not set yet).
    private ObjectNode bodyExample(final JsonNode bodySchema, final JsonNode override, final boolean scenario) {
        final JsonNode   declared = this.operations.resolve(bodySchema).get("example");
        final ObjectNode example  = declared instanceof ObjectNode object ? object.deepCopy() : object();
        if(scenario) {
            BODY_REFERENCES.forEach((field, variable) -> {
                if(example.has(field)) {
                    example.put(field, "{{" + variable + "}}");
                }
            });
        }
        if(override != null) {
            override.properties().forEach(entry -> example.set(entry.getKey(), entry.getValue()));
        }
        final ObjectNode merged = object();
        example.properties().forEach(entry -> {
            if(! entry.getValue().isNull()) {
                merged.set(entry.getKey(), entry.getValue());
            }
        });
        return merged;
    }

}
