package edu.lyra.members.api.postman;

import java.util.List;
import java.util.Map;

import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.dataformat.yaml.YAMLMapper;

/**
 * The stories the Postman collection tells about the API, as written in {@code postman/scenarios.yaml}: each scenario
 * becomes a folder of ordered, self-checking requests (see the file's own header for what a step may set).
 *
 * @param scenarios the scenarios, in the order they appear in the collection
 *
 * @author Esteban Cristóbal Rodríguez
 */
public record Scenarios(List<Scenario> scenarios) {

    private static final YAMLMapper YAML =
            YAMLMapper.builder().enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).build();

    /**
     * Parses a scenarios file. An unknown field anywhere in it is an error, so a misspelled step option can't silently
     * do nothing.
     *
     * @param yaml the file's contents
     *
     * @return the parsed scenarios
     */
    public static Scenarios parse(final String yaml) {
        return YAML.readValue(yaml, Scenarios.class);
    }

    /**
     * One scenario.
     *
     * @param name        the folder's name
     * @param description markdown shown on the folder
     * @param as          the persona calling every step that doesn't name its own; {@code admin} when absent
     * @param steps       the steps, in order
     */
    public record Scenario(String name, String description, String as, List<Step> steps) {}

    /**
     * One request of a scenario.
     *
     * @param op     the {@code operationId} of the operation it calls
     * @param as     the persona calling it, instead of the scenario's
     * @param label  its name, instead of the operation's summary
     * @param note   extra text shown above the request's documentation
     * @param params path parameters, instead of the {@code {{...Id}}} variable named after the entity, and query
     *               parameters, instead of their default
     * @param body   fields overriding the request body's example; a field set to {@code null} is left out
     * @param expect the status the step expects, instead of the operation's success status
     * @param save   the variable receiving the response's id (a string), or a {@code {variable: jsonField}} map
     */
    public record Step(String op, String as, String label, String note, Map<String, String> params, JsonNode body,
                       Integer expect, JsonNode save) {}

}
