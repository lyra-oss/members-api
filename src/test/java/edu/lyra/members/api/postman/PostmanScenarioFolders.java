package edu.lyra.members.api.postman;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import edu.lyra.members.api.postman.Scenarios.Scenario;
import edu.lyra.members.api.postman.Scenarios.Step;
import lombok.RequiredArgsConstructor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import static edu.lyra.members.api.postman.PostmanJson.object;

/**
 * Turns the hand-written scenarios into folders of ordered, self-checking requests.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@RequiredArgsConstructor
final class PostmanScenarioFolders {

    private static final List<String> PERSONAS = List.of("admin", "parent", "teacher");

    private final OpenApiOperations operations;
    private final PostmanRequests   requests;
    private final PostmanResponses  responses;

    ObjectNode folder(final Scenario scenario) {
        final String persona = scenario.as() != null ? scenario.as() : "admin";
        final List<ObjectNode> steps = new ArrayList<>();
        final Set<String>      names = new HashSet<>();
        for(final Step step : scenario.steps()) {
            final ObjectNode request = this.step(step, persona);
            final String     name    = request.path("name").asString();
            // Postman keeps the order of the steps in a field of its own, so only the name tells two of them apart.
            if(! names.add(name)) {
                throw new IllegalStateException("scenarios.yaml: \"" + scenario.name() + "\" has two steps named \"" +
                                                name + "\": give one a label");
            }
            steps.add(request);
        }
        return object("name", scenario.name(), "description", scenario.description().strip(), "item", steps);
    }

    private ObjectNode step(final Step step, final String scenarioPersona) {
        final Operation o       = this.operations.byId(step.op());
        final String    persona = step.as() != null ? step.as() : scenarioPersona;
        if(! PERSONAS.contains(persona)) {
            throw new IllegalStateException("scenarios.yaml: unknown persona \"" + persona + "\"");
        }
        final int        expect  = step.expect() != null ? step.expect() : o.successCode();
        final ObjectNode request = this.requests.build(o, persona, step.params(), step.body(), true);
        if(step.note() != null) {
            request.put("description", step.note() + "\n\n" + request.path("description").asString());
        }
        final String label = step.label() != null ? step.label() : o.op().path("summary").asString();
        //@formatter:off
        return object("name", label,
                      "request", request,
                      "response", List.of(this.responses.saved(o, expect, request)),
                      "event", PostmanResponses.testEvent(o, expect, savedVariables(step, o, expect)));
        //@formatter:on
    }

    // What a step keeps from its response: the variable(s) it names, or - for a 201 - the new entity's id.
    private static Map<String, String> savedVariables(final Step step, final Operation o, final int expect) {
        final Map<String, String> save  = new LinkedHashMap<>();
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

    // Every operation must appear in at least one scenario step that expects its success status - the scenarios are
    // the API's tested documentation, and the collection run is what verifies every route's happy path end to end.
    void requireEveryOperationCovered(final Scenarios scenarios) {
        final Set<String> covered = new HashSet<>();
        for(final Scenario scenario : scenarios.scenarios()) {
            for(final Step step : scenario.steps()) {
                final Operation o = this.operations.byId(step.op());
                if(step.expect() == null || step.expect() == o.successCode()) {
                    covered.add(step.op());
                }
            }
        }
        final List<String> missing = this.operations.all().stream().map(Operation::id)
                                                    .filter(id -> ! covered.contains(id)).toList();
        if(! missing.isEmpty()) {
            throw new IllegalStateException("scenarios.yaml has no successful step for: " + String.join(", ", missing));
        }
    }

}
