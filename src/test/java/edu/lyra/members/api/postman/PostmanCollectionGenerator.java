package edu.lyra.members.api.postman;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import edu.lyra.members.api.postman.Scenarios.Scenario;
import edu.lyra.members.api.postman.Scenarios.Step;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import static edu.lyra.members.api.postman.PostmanJson.object;
import static edu.lyra.members.api.postman.PostmanJson.pretty;

/**
 * Builds the Postman collection (v2.1 JSON, converted to Postman's folder format afterwards by the Postman CLI) from
 * the application's OpenAPI description and the hand-written scenarios.
 *
 * <p>The collection has two parts: <em>Scenarios</em>, one folder per scenario of ordered, self-checking requests
 * that create their own data and clean up after themselves, and <em>Endpoints</em>, the reference of every operation
 * with its documentation and every documented response saved as an example. Everything is deterministic - no random
 * ids, no timestamps and a fixed ordering, so the same inputs always yield the same output, which is what lets CI check
 * the committed collection with a plain diff.
 *
 * @author Esteban Cristóbal Rodríguez
 */
public final class PostmanCollectionGenerator {

    private static final List<String> PERSONAS = List.of("admin", "parent", "teacher");

    // Operations whose happy path needs a caller other than the admin (POST /kids requires the caller to already be a
    // registered parent).
    private static final Map<String, String> PERSONA_OVERRIDES = Map.of("kidCreate", "parent");

    private static final List<String> METHOD_ORDER = List.of("get", "post", "put", "patch", "delete");

    // The singular entity name per first path segment, used to name the variable holding an entity's id.
    private static final Map<String, String> SINGULAR =
            Map.of("schools", "school", "teachers", "teacher", "parents", "parent", "kids", "kid", "classrooms",
                   "classroom", "persons", "person");

    // A request body's reference to another entity -> the variable holding that entity's id.
    private static final Map<String, String> BODY_REFERENCES =
            Map.of("school", "schoolId", "tutor", "teacherId", "parent", "parentId", "classroom", "classroomId");

    private static final Map<Integer, String> REASONS =
            Map.of(200, "OK", 201, "Created", 204, "No Content", 400, "Bad Request", 401, "Unauthorized", 403,
                   "Forbidden", 404, "Not Found", 409, "Conflict", 422, "Unprocessable Content");

    private static final Pattern PATH_PARAMETER = Pattern.compile("^\\{(\\w+)}$");

    private final JsonNode        spec;
    private final Scenarios       scenarios;
    private final List<String>    tokenScript;
    private final List<Operation> operations;

    private PostmanCollectionGenerator(
            final JsonNode spec,
            final Scenarios scenarios,
            final List<String> tokenScript
    ) {
        this.spec        = spec;
        this.scenarios   = scenarios;
        this.tokenScript = tokenScript;
        this.operations  = this.operationsIn(spec);
    }

    /**
     * Generates the collection.
     *
     * @param spec        the OpenAPI description
     * @param scenarios   the scenarios to turn into folders of requests
     * @param tokenScript the lines of the collection's pre-request script, which fetches an access token per persona
     *
     * @return the collection, as a Postman v2.1 JSON tree
     *
     * @throws IllegalStateException if a scenario names an unknown operation or persona, or if some operation has no
     *                               step that expects its success status
     */
    public static ObjectNode generate(final JsonNode spec, final Scenarios scenarios, final List<String> tokenScript) {
        return new PostmanCollectionGenerator(spec, scenarios, tokenScript).build();
    }

    /**
     * Prints a collection the way it is written to disk: indented by two spaces, ending with a newline.
     *
     * @param collection the collection {@link #generate} returned
     *
     * @return its text
     */
    public static String print(final ObjectNode collection) {
        return pretty(collection) + "\n";
    }

    // ----------------------------------------------------------------------------------------------------------
    // Operations
    // ----------------------------------------------------------------------------------------------------------

    private record Operation(String path, String method, JsonNode op) {

        String id() {
            return this.op.path("operationId").asString();
        }

        String tag() {
            return this.op.path("tags").get(0).asString();
        }

        JsonNode response(final int code) {
            final JsonNode response = this.op.path("responses").get(String.valueOf(code));
            if(response == null) {
                throw new IllegalStateException(this.id() + " documents no " + code + " response");
            }
            return response;
        }

        int successCode() {
            for(final String code : this.op.path("responses").propertyNames()) {
                if(code.startsWith("2")) {
                    return Integer.parseInt(code);
                }
            }
            throw new IllegalStateException(this.id() + " documents no successful response");
        }

        String entity() {
            return SINGULAR.get(this.path.split("/")[1]);
        }

    }

    private List<Operation> operationsIn(final JsonNode document) {
        final List<String> tagOrder = new ArrayList<>();
        document.path("tags").forEach(tag -> tagOrder.add(tag.path("name").asString()));
        final List<Operation> found = new ArrayList<>();
        document.path("paths").properties().forEach(path -> path.getValue().properties().forEach(
                method -> found.add(new Operation(path.getKey(), method.getKey(), method.getValue()))));
        //@formatter:off
        found.sort(Comparator.<Operation>comparingInt(o -> tagOrder.indexOf(o.tag()))
                             .thenComparing(Operation::path)
                             .thenComparingInt(o -> METHOD_ORDER.indexOf(o.method())));
        //@formatter:on
        return found;
    }

    private Operation operation(final String id) {
        return this.operations.stream().filter(o -> o.id().equals(id)).findFirst().orElseThrow(
                () -> new IllegalStateException("scenarios.yaml: unknown operationId \"" + id + "\""));
    }

    private JsonNode resolve(final JsonNode node) {
        if(node != null && node.has("$ref")) {
            final String ref = node.path("$ref").asString();
            return this.resolve(this.spec.path("components").path("schemas").path(ref.substring(ref.lastIndexOf('/') + 1)));
        }
        return node;
    }

    // The example a response documents: its media type's first example, else its schema's own.
    private JsonNode exampleOf(final JsonNode content) {
        if(content == null || content.isEmpty()) {
            return null;
        }
        final JsonNode media = content.values().iterator().next();
        if(media.has("examples")) {
            return media.path("examples").values().iterator().next().path("value");
        }
        final JsonNode example = this.resolve(media.path("schema")).get("example");
        return example == null || example.isNull() ? null : example;
    }

    // ----------------------------------------------------------------------------------------------------------
    // Requests
    // ----------------------------------------------------------------------------------------------------------

    private static ObjectNode script(final List<String> lines) {
        return object("type", "text/javascript", "exec", lines);
    }

    private static ObjectNode bearer(final String persona) {
        return object("type", "bearer", "bearer",
                      List.of(object("key", "token", "value", "{{token_" + persona + "}}", "type", "string")));
    }

    private String pathVariable(final Operation o, final String name, final Map<String, String> overrides) {
        if(overrides != null && overrides.containsKey(name)) {
            return overrides.get(name);
        }
        final String entity = "id".equals(name) ? o.entity() : name.replaceFirst("Id$", "");
        return "{{" + entity + "Id}}";
    }

    private String markdownDoc(final Operation o) {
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

    private ObjectNode savedResponse(final Operation o, final int code, final ObjectNode request) {
        final JsonNode response = o.response(code);
        final JsonNode example  = this.exampleOf(response.get("content"));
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

    private ObjectNode buildRequest(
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
                variables.add(object("key", match.group(1), "value", this.pathVariable(o, match.group(1), params)));
                segments.add(":" + match.group(1));
            } else {
                segments.add(segment);
            }
        }
        final List<ObjectNode> query = new ArrayList<>();
        final List<String>     queryRaw = new ArrayList<>();
        for(final JsonNode parameter : o.op().path("parameters")) {
            if(! "query".equals(parameter.path("in").asString())) {
                continue;
            }
            final String  name     = parameter.path("name").asString();
            final JsonNode fallback = parameter.path("schema").get("default");
            final String  value    = fallback != null ? fallback.asString() : "";
            final boolean disabled = "sort".equals(name);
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
                "description", this.markdownDoc(o),
                "body", body,
                // Set on every request rather than once on the collection: the Postman CLI invents a random id for
                // a collection-level auth block, which would make the generated files differ from run to run.
                "auth", bearer(persona));
        //@formatter:on
    }

    // The request body's example, with the fields naming another entity pointing at that entity's id variable (in a
    // scenario) and the scenario step's own overrides applied. A null override removes the field (e.g. an optional
    // reference a scenario does not set yet).
    private ObjectNode bodyExample(final JsonNode bodySchema, final JsonNode override, final boolean scenario) {
        final JsonNode  declared = this.resolve(bodySchema).get("example");
        final ObjectNode example = declared instanceof ObjectNode object ? object.deepCopy() : object();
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

    private List<String> testScript(final Operation o, final int code, final Map<String, String> save) {
        final boolean  json = o.response(code).has("content");
        final boolean  success = String.valueOf(code).startsWith("2");
        final List<String> lines = new ArrayList<>();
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

    private ObjectNode referenceItem(final Operation o) {
        final String     persona = PERSONA_OVERRIDES.getOrDefault(o.id(), "admin");
        final ObjectNode request = this.buildRequest(o, persona, null, null, false);
        final List<ObjectNode> responses = new ArrayList<>();
        o.op().path("responses").propertyNames().forEach(
                code -> responses.add(this.savedResponse(o, Integer.parseInt(code), request)));
        //@formatter:off
        return object("name", o.op().path("summary").asString(),
                      "request", request,
                      "response", responses,
                      "event", testEvent(this.testScript(o, o.successCode(), Map.of())));
        //@formatter:on
    }

    private static List<ObjectNode> testEvent(final List<String> lines) {
        return List.of(object("listen", "test", "script", script(lines)));
    }

    private ObjectNode scenarioStep(final Step step, final int index, final String scenarioPersona) {
        final Operation o       = this.operation(step.op());
        final String    persona = step.as() != null ? step.as() : scenarioPersona;
        if(! PERSONAS.contains(persona)) {
            throw new IllegalStateException("scenarios.yaml: unknown persona \"" + persona + "\"");
        }
        final int expect = step.expect() != null ? step.expect() : o.successCode();
        final ObjectNode request = this.buildRequest(o, persona, step.params(), step.body(), true);
        if(step.note() != null) {
            request.put("description", step.note() + "\n\n" + request.path("description").asString());
        }
        final String label = step.label() != null ? step.label() : o.op().path("summary").asString();
        //@formatter:off
        return object("name", (index + 1) + ". " + label,
                      "request", request,
                      "response", List.of(this.savedResponse(o, expect, request)),
                      "event", testEvent(this.testScript(o, expect, this.savedVariables(step, o, expect))));
        //@formatter:on
    }

    // What a step keeps from its response: the variable(s) it names, or - for a 201 - the new entity's id.
    private Map<String, String> savedVariables(final Step step, final Operation o, final int expect) {
        final Map<String, String> save = new LinkedHashMap<>();
        final JsonNode            named = step.save();
        if(named != null && named.isString()) {
            save.put(named.asString(), "id");
        } else if(named != null && named.isObject()) {
            named.properties().forEach(entry -> save.put(entry.getKey(), entry.getValue().asString()));
        } else if(expect == 201) {
            save.put(o.entity() + "Id", "id");
        }
        return save;
    }

    private ObjectNode scenarioFolder(final Scenario scenario) {
        final String persona = scenario.as() != null ? scenario.as() : "admin";
        final List<ObjectNode> steps = new ArrayList<>();
        for(int i = 0; i < scenario.steps().size(); i++) {
            steps.add(this.scenarioStep(scenario.steps().get(i), i, persona));
        }
        return object("name", scenario.name(), "description", scenario.description().strip(), "item", steps);
    }

    // ----------------------------------------------------------------------------------------------------------
    // Collection
    // ----------------------------------------------------------------------------------------------------------

    private ObjectNode build() {
        //@formatter:off
        final ObjectNode collection = object(
                "info", object("name", this.spec.path("info").path("title").asString(),
                               "description", this.overview(),
                               "schema", "https://schema.getpostman.com/json/collection/v2.1.0/collection.json"),
                "event", List.of(object("listen", "prerequest", "script", script(this.tokenScript))),
                "variable", this.variables(),
                "item", List.of(
                        object("name", "Scenarios",
                               "description", "Complete stories through the API. Each folder can be run on its own: "
                                              + "it creates the data it needs, checks every response and removes "
                                              + "what it created.",
                               "item", this.scenarios.scenarios().stream().map(this::scenarioFolder).toList()),
                        object("name", "Endpoints",
                               "description", "Every operation of the API, grouped by resource.",
                               "item", this.tagFolders())));
        //@formatter:on
        // After the scenarios are built, so a step naming an unknown operation or persona is reported as exactly that
        // rather than as a gap in coverage.
        this.requireEveryOperationCovered();
        return collection;
    }

    private List<ObjectNode> tagFolders() {
        final List<ObjectNode> folders = new ArrayList<>();
        this.spec.path("tags").forEach(tag -> folders.add(object(
                "name", tag.path("name").asString(), "description", tag.path("description").asString(), "item",
                this.operations.stream().filter(o -> o.tag().equals(tag.path("name").asString()))
                               .map(this::referenceItem).toList())));
        return folders;
    }

    // Every operation must appear in at least one scenario step that expects its success status - the scenarios are
    // the API's tested documentation, and the collection run is what verifies every route's happy path end to end.
    private void requireEveryOperationCovered() {
        final Set<String> covered = new HashSet<>();
        for(final Scenario scenario : this.scenarios.scenarios()) {
            for(final Step step : scenario.steps()) {
                final Operation o = this.operation(step.op());
                if(step.expect() == null || step.expect() == o.successCode()) {
                    covered.add(step.op());
                }
            }
        }
        final List<String> missing = this.operations.stream().map(Operation::id).filter(id -> ! covered.contains(id))
                                         .toList();
        if(! missing.isEmpty()) {
            throw new IllegalStateException("scenarios.yaml has no successful step for: " + String.join(", ", missing));
        }
    }

    // Default value of each entity's id variable: the id that entity's example uses throughout the OpenAPI description.
    private List<ObjectNode> variables() {
        final List<ObjectNode> variables = new ArrayList<>();
        variables.add(object("key", "baseUrl", "value", "http://localhost/v0"));
        this.spec.path("components").path("schemas").properties().forEach(schema -> {
            final String name = schema.getKey();
            final JsonNode id = schema.getValue().path("example").get("id");
            if(name.endsWith("Model") && ! name.startsWith("Paged") && id != null) {
                variables.add(object("key", name.substring(0, name.length() - "Model".length()).toLowerCase() + "Id",
                                     "value", id.asString()));
            }
        });
        return variables;
    }

    private String overview() {
        final JsonNode scopes = this.spec.path("components").path("securitySchemes").path("oauth2").path("flows")
                                         .path("password").path("scopes");
        final List<String> catalog = new ArrayList<>();
        scopes.properties().forEach(scope -> catalog.add("- `" + scope.getKey() + "` - " + scope.getValue().asString()));
        //@formatter:off
        return """
                %s.

                ## Try it

                1. Pick the **local** environment and set the identity-provider variables (`tokenUrl`, `clientId`, and each
                   persona's `...Username` / `...Password`). Tokens are fetched automatically before every request.
                2. Run a folder under **Scenarios** (right-click, *Run folder*): each is a complete, self-checking story through the
                   API, creating its own data and cleaning up after itself.
                3. Browse **Endpoints** for the full reference of every operation, with its required scope, request body and every
                   documented response.

                ## Who calls it

                Every request carries a bearer token for one of three personas: **admin** (can do everything), **parent** and
                **teacher** (self-registration and their own records). Required scopes per operation are listed on each request;
                the full catalog is:

                %s

                ## Errors

                Failures are RFC 9457 problem details (`application/problem+json`) with a `title`, a `status` and, for
                validation errors, an `errors` array naming each offending property.""".formatted(
                this.spec.path("info").path("description").asString(), String.join("\n", catalog));
        //@formatter:on
    }

}
