package edu.lyra.members.api.postman;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import tools.jackson.databind.JsonNode;

/**
 * Reads the operations, and the examples they document, out of an OpenAPI description, in a fixed order.
 *
 * @author Esteban Cristóbal Rodríguez
 */
final class OpenApiOperations {

    private static final List<String> METHOD_ORDER = List.of("get", "post", "put", "patch", "delete");

    private final JsonNode        spec;
    private final List<Operation> operations;

    OpenApiOperations(final JsonNode spec) {
        this.spec       = spec;
        this.operations = operationsIn(spec);
    }

    JsonNode spec() {
        return this.spec;
    }

    List<Operation> all() {
        return this.operations;
    }

    Operation byId(final String id) {
        return this.operations.stream().filter(o -> o.id().equals(id)).findFirst().orElseThrow(
                () -> new IllegalStateException("scenarios.yaml: unknown operationId \"" + id + "\""));
    }

    JsonNode resolve(final JsonNode node) {
        if(node != null && node.has("$ref")) {
            final String ref = node.path("$ref").asString();
            return this.resolve(
                    this.spec.path("components").path("schemas").path(ref.substring(ref.lastIndexOf('/') + 1)));
        }
        return node;
    }

    // The example a response documents: its media type's first example, else its schema's own.
    JsonNode exampleOf(final JsonNode content) {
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

    private static List<Operation> operationsIn(final JsonNode document) {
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

}
