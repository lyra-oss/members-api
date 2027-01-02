package edu.lyra.members.api.config.web;

import java.util.Locale;
import java.util.Map;

import io.swagger.v3.oas.models.media.Schema;
import lombok.experimental.UtilityClass;

/**
 * The relation a model's collection is embedded under: the one the model declares with the {@value #EXTENSION}
 * extension, which mirrors its {@code @Relation}, or its name pluralised.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@UtilityClass
class CollectionRelation {

    /** The vendor extension a model sets when its relation is not its name pluralised; it is removed once used. */
    static final String EXTENSION = "x-collection-rel";

    private static final String MODEL_SUFFIX = "Model";

    @SuppressWarnings("rawtypes")
    static String of(final String model, final Map<String, Schema> schemas) {
        final Schema<?> schema   = schemas.get(model);
        final Object    declared = schema == null || schema.getExtensions() == null ?
                                   null : schema.getExtensions().get(EXTENSION);
        if(declared != null) {
            return declared.toString();
        }
        return model.substring(0, model.length() - MODEL_SUFFIX.length()).toLowerCase(Locale.ROOT) + "s";
    }

}
