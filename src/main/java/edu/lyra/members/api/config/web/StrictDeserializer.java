package edu.lyra.members.api.config.web;

import java.math.BigDecimal;

import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.BeanDescription;
import tools.jackson.databind.DeserializationConfig;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.deser.ValueDeserializerModifier;
import tools.jackson.databind.deser.std.DelegatingDeserializer;
import tools.jackson.databind.exc.MismatchedInputException;
import tools.jackson.databind.type.LogicalType;

/**
 * Reads a value as Jackson does, but for a few things that Jackson has no setting for. It refuses:
 *
 * <ul>
 *     <li>A {@code null}. The API would take it for a field that was left out, and not do what the client asked for.
 *     {@code Nulls.FAIL} would refuse a record whose field is left out too.</li>
 *     <li>A date written as a list of numbers, where an empty one is no date.</li>
 *     <li>A text with half of a character ({@code "\\ud83d"}), which is no Unicode text and can't be stored.</li>
 * </ul>
 *
 * <p>It accepts {@code 3.0} as the integer that it is for JSON Schema, and still not {@code 3.5}.
 *
 * @author Esteban Cristóbal Rodríguez
 */
final class StrictDeserializer
        extends DelegatingDeserializer {

    private StrictDeserializer(final ValueDeserializer<?> deserializer) {
        super(deserializer);
    }

    /**
     * Applies this to every type.
     *
     * @return what to give to the mapper
     */
    static ValueDeserializerModifier everywhere() {
        return new ValueDeserializerModifier() {
            @Override
            public ValueDeserializer<?> modifyDeserializer(
                    final DeserializationConfig config,
                    final BeanDescription.Supplier description,
                    final ValueDeserializer<?> deserializer
            ) {
                return new StrictDeserializer(deserializer);
            }
        };
    }

    @Override
    protected ValueDeserializer<?> newDelegatingInstance(final ValueDeserializer<?> deserializer) {
        return new StrictDeserializer(deserializer);
    }

    @Override
    public Object deserialize(final JsonParser parser, final DeserializationContext context) {
        if(this.logicalType() == LogicalType.DateTime && parser.isExpectedStartArrayToken()) {
            throw this.mismatch(context, "a list is not a date");
        }
        if(this.handledType() == Integer.class && parser.currentToken() == JsonToken.VALUE_NUMBER_FLOAT) {
            return this.wholeNumber(parser.getDecimalValue(), context);
        }
        final Object value = super.deserialize(parser, context);
        if(value instanceof final String text && text.codePoints().anyMatch(StrictDeserializer::isHalf)) {
            throw this.mismatch(context, "half of a character is not a text");
        }
        return value;
    }

    private static boolean isHalf(final int character) {
        return Character.getType(character) == Character.SURROGATE;
    }

    private MismatchedInputException mismatch(final DeserializationContext context, final String reason) {
        return MismatchedInputException.from(context.getParser(), this.handledType(), reason);
    }

    private Object wholeNumber(final BigDecimal number, final DeserializationContext context) {
        try {
            return number.intValueExact();
        } catch(final ArithmeticException _) {
            throw this.mismatch(context, "not a whole number, or too large");
        }
    }

    @Override
    public Object getNullValue(final DeserializationContext context) {
        throw this.mismatch(context, "null is not a value: leave the field out");
    }

}
