package edu.lyra.members.api.postman;

import java.util.Collection;

import tools.jackson.core.util.DefaultIndenter;
import tools.jackson.core.util.DefaultPrettyPrinter;
import tools.jackson.core.util.Separators;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Builds and prints the JSON trees the generator works with. Objects keep the order their keys were added in - the
 * generated files have to be byte-identical from one run to the next, so nothing here is ever sorted or hashed.
 *
 * @author Esteban Cristóbal Rodríguez
 */
final class PostmanJson {

    static final JsonMapper MAPPER = JsonMapper.builder().build();

    // Two-space indentation, "key": value and bare [] / {} - the layout the request bodies and saved responses are
    // shown in.
    private static final DefaultPrettyPrinter PRETTY = prettyPrinter();

    private PostmanJson() {
    }

    private static DefaultPrettyPrinter prettyPrinter() {
        //@formatter:off
        final Separators separators = Separators.createDefaultInstance()
                                                .withObjectNameValueSpacing(Separators.Spacing.AFTER)
                                                .withObjectEmptySeparator("")
                                                .withArrayEmptySeparator("");
        final DefaultIndenter indenter = new DefaultIndenter("  ", "\n");
        return new DefaultPrettyPrinter(separators).withObjectIndenter(indenter).withArrayIndenter(indenter);
        //@formatter:on
    }

    /**
     * An object with the given properties, in the given order. A property whose value is {@code null} is left out.
     *
     * @param keysAndValues alternating property names and values (a {@link JsonNode}, a string, a number, a boolean or
     *                      a collection of those)
     *
     * @return the object
     */
    static ObjectNode object(final Object... keysAndValues) {
        final ObjectNode node = MAPPER.createObjectNode();
        for(int i = 0; i < keysAndValues.length; i += 2) {
            final Object value = keysAndValues[i + 1];
            if(value != null) {
                node.set((String) keysAndValues[i], toNode(value));
            }
        }
        return node;
    }

    /**
     * An array of the given values.
     *
     * @param values the elements
     *
     * @return the array
     */
    static ArrayNode array(final Collection<?> values) {
        final ArrayNode node = MAPPER.createArrayNode();
        values.forEach(value -> node.add(toNode(value)));
        return node;
    }

    static JsonNode toNode(final Object value) {
        return value instanceof Collection<?> collection ? array(collection) : MAPPER.valueToTree(value);
    }

    /**
     * Prints a tree indented by two spaces.
     *
     * @param node the tree
     *
     * @return its text
     */
    static String pretty(final JsonNode node) {
        return MAPPER.writer().with(PRETTY).writeValueAsString(node);
    }

}
