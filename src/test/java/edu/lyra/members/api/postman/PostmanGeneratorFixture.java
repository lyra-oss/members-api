package edu.lyra.members.api.postman;

import java.util.List;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

abstract class PostmanGeneratorFixture {

    static ObjectNode generate(final String scenarios) {
        return PostmanCollectionGenerator.generate(PostmanJson.MAPPER.readTree(PostmanTestSpec.SPEC), Scenarios.parse(scenarios),
                                                   List.of("// token", "pm.sendRequest();"));
    }

    static JsonNode folder(final JsonNode parent, final String name) {
        for(final JsonNode item : parent.path("item")) {
            if(name.equals(item.path("name").asString())) {
                return item;
            }
        }
        throw new AssertionError("no folder " + name + " in " + parent.path("name").asString());
    }

    static JsonNode scenarioStep(final ObjectNode collection, final String scenario, final int index) {
        return folder(collection, "Scenarios").path("item").get(0).path("name").asString().equals(scenario)
               ? folder(collection, "Scenarios").path("item").get(0).path("item").get(index)
               : folder(collection, "Scenarios").path("item").get(1).path("item").get(index);
    }

}
