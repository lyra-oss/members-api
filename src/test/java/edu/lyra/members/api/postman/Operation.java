package edu.lyra.members.api.postman;

import java.util.Map;

import tools.jackson.databind.JsonNode;

/**
 * One operation of the OpenAPI description: an HTTP method on a path.
 *
 * @param path   the path, with its parameters in braces
 * @param method the lower-case HTTP method
 * @param op     the operation object
 */
record Operation(String path, String method, JsonNode op) {

    // The singular entity name per first path segment, used to name the variable holding an entity's id.
    private static final Map<String, String> SINGULAR =
            Map.of("schools", "school", "teachers", "teacher", "parents", "parent", "kids", "kid", "classrooms",
                   "classroom", "adults", "adult");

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
