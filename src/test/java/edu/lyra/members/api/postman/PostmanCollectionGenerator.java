package edu.lyra.members.api.postman;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import static edu.lyra.members.api.ApiRoot.API_PATH;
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

    // Operations whose happy path needs a caller other than the admin (POST /kids requires the caller to already be a
    // registered parent).
    private static final Map<String, String> PERSONA_OVERRIDES = Map.of("kidCreate", "parent");

    private final JsonNode     spec;
    private final Scenarios    scenarios;
    private final List<String> tokenScript;

    private final OpenApiOperations      operations;
    private final PostmanRequests        requests;
    private final PostmanResponses       responses;
    private final PostmanScenarioFolders folders;

    private PostmanCollectionGenerator(
            final JsonNode spec,
            final Scenarios scenarios,
            final List<String> tokenScript
    ) {
        this.spec        = spec;
        this.scenarios   = scenarios;
        this.tokenScript = tokenScript;
        this.operations  = new OpenApiOperations(spec);
        this.requests    = new PostmanRequests(this.operations);
        this.responses   = new PostmanResponses(this.operations);
        this.folders     = new PostmanScenarioFolders(this.operations, this.requests, this.responses);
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

    private ObjectNode build() {
        //@formatter:off
        final ObjectNode collection = object(
                "info", object("name", this.spec.path("info").path("title").asString(),
                               "description", PostmanOverview.of(this.spec),
                               "schema", "https://schema.getpostman.com/json/collection/v2.1.0/collection.json"),
                "event", List.of(object("listen", "prerequest",
                                        "script", PostmanResponses.script(this.tokenScript))),
                "variable", this.variables(),
                "item", List.of(
                        object("name", "Scenarios",
                               "description", "Complete stories through the API. Each folder can be run on its own: "
                                              + "it creates the data it needs, checks every response and removes "
                                              + "what it created.",
                               "item", this.scenarios.scenarios().stream().map(this.folders::folder).toList()),
                        object("name", "Endpoints",
                               "description", "Every operation of the API, grouped by resource.",
                               "item", this.tagFolders())));
        //@formatter:on
        // After the scenarios are built, so a step naming an unknown operation or persona is reported as exactly that
        // rather than as a gap in coverage.
        this.folders.requireEveryOperationCovered(this.scenarios);
        return collection;
    }

    private List<ObjectNode> tagFolders() {
        final List<ObjectNode> tagFolders = new ArrayList<>();
        this.spec.path("tags").forEach(tag -> tagFolders.add(object(
                "name", tag.path("name").asString(), "description", tag.path("description").asString(), "item",
                this.operations.all().stream().filter(o -> o.tag().equals(tag.path("name").asString()))
                               .map(this::referenceItem).toList())));
        return tagFolders;
    }

    private ObjectNode referenceItem(final Operation o) {
        final String           persona   = PERSONA_OVERRIDES.getOrDefault(o.id(), "admin");
        final ObjectNode       request   = this.requests.build(o, persona, null, null, false);
        final List<ObjectNode> saved     = new ArrayList<>();
        o.op().path("responses").propertyNames().forEach(
                code -> saved.add(this.responses.saved(o, Integer.parseInt(code), request)));
        //@formatter:off
        return object("name", o.op().path("summary").asString(),
                      "request", request,
                      "response", saved,
                      "event", PostmanResponses.testEvent(o, o.successCode(), Map.of()));
        //@formatter:on
    }

    // Default value of each entity's id variable: the id that entity's example uses throughout the OpenAPI description.
    private List<ObjectNode> variables() {
        final List<ObjectNode> variables = new ArrayList<>();
        variables.add(object("key", "baseUrl", "value", "http://localhost" + API_PATH));
        this.spec.path("components").path("schemas").properties().forEach(schema -> {
            final String   name = schema.getKey();
            final JsonNode id   = schema.getValue().path("example").get("id");
            if(name.endsWith("Model") && ! name.startsWith("Paged") && id != null) {
                variables.add(object("key", name.substring(0, name.length() - "Model".length()).toLowerCase() + "Id",
                                     "value", id.asString()));
            }
        });
        return variables;
    }

}
