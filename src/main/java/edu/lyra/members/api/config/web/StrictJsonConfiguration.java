package edu.lyra.members.api.config.web;

import java.util.stream.Stream;

import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.cfg.CoercionAction;
import tools.jackson.databind.cfg.CoercionInputShape;
import tools.jackson.databind.module.SimpleModule;

/**
 * Makes the API read only the JSON types that its description declares. Jackson would turn {@code false} into the name
 * "false" and {@code 0} into a date of 1970, and would ignore a {@code null}, as if the client had not asked to remove
 * the value.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Configuration
class StrictJsonConfiguration {

    @Bean
    JsonMapperBuilderCustomizer declaredTypesOnly() {
        return builder -> builder
                .addModule(new SimpleModule().setDeserializerModifier(StrictDeserializer.everywhere()))
                .withCoercionConfigDefaults(coercions -> Stream.of(CoercionInputShape.values()).forEach(
                        shape -> coercions.setCoercion(shape, CoercionAction.Fail)));
    }

}
