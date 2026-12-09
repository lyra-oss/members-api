package edu.lyra.members.api.config.web;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.Schema;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Gives every request body and response model in the OpenAPI description one whole-object example, assembled from the
 * per-property {@code @Schema(example = ...)} values the records and models already declare.
 *
 * <p>This is what the generated Postman collection (and any other consumer) shows as the example body of a request or
 * a saved response. Without it, tools that only look at an object's own {@code example} - not at its properties' -
 * would fall back to placeholder or randomly generated values, making the output both uninformative and different on
 * every run. The examples are built with ordered maps and no randomness, so the exported description stays
 * byte-identical from one run to the next.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Configuration
class OpenApiExamplesConfiguration {

    private static final String BASE_URL     = "http://localhost/v0";
    // Vendor extension a model sets when its collection relation is not its name pluralised; it mirrors the model's
    // @Relation and is removed from the description once used.
    private static final String COLLECTION_REL = "x-collection-rel";

    private static final String MODEL_SUFFIX = "Model";
    private static final String PAGED_PREFIX = "PagedModel";
    private static final String LINKS = "_links";
    private static final String ROOT_MODEL   = "RootModel";
    private static final int    PAGE_SIZE    = 20;

    @Bean
    OpenApiCustomizer schemaExamples() {
        return this::addExamples;
    }

    @SuppressWarnings("rawtypes")
    private void addExamples(final OpenAPI openApi) {
        final Map<String, Schema> schemas = openApi.getComponents().getSchemas();
        schemas.forEach((name, schema) -> {
            if(! name.startsWith(PAGED_PREFIX) && ! ROOT_MODEL.equals(name)) {
                this.setIfPresent(schema, this.objectExample(name, schema, schemas));
            }
        });
        schemas.forEach((name, schema) -> {
            if(name.startsWith(PAGED_PREFIX)) {
                this.setIfPresent(schema, this.pageExample(name, schemas));
            }
        });
        // The entry point has no properties of its own, only links - one to every collection, which are exactly the
        // ones the paged models above are named after.
        final Schema root = schemas.get(ROOT_MODEL);
        if(root != null) {
            root.setExample(this.rootExample(schemas));
        }
        schemas.values().stream().filter(schema -> schema.getExtensions() != null)
               .forEach(schema -> schema.getExtensions().remove(COLLECTION_REL));
    }

    // A schema with nothing to show gets no example at all, rather than an explicit "example": null.
    @SuppressWarnings("rawtypes")
    private void setIfPresent(final Schema schema, final Object example) {
        if(example != null && ! (example instanceof Map<?, ?> map && map.isEmpty())) {
            schema.setExample(example);
        }
    }

    @SuppressWarnings("rawtypes")
    private Map<String, Object> rootExample(final Map<String, Schema> schemas) {
        final Map<String, Object> links = new LinkedHashMap<>();
        schemas.keySet().stream().filter(name -> name.startsWith(PAGED_PREFIX))
               .map(name -> this.relation(name.substring(PAGED_PREFIX.length()), schemas)).sorted()
               .forEach(rel -> links.put(rel, Map.of("href", "%s/%s".formatted(BASE_URL, rel))));
        return Map.of(LINKS, links);
    }

    @SuppressWarnings("rawtypes")
    private Map<String, Object> objectExample(
            final String name, final Schema<?> schema, final Map<String, Schema> schemas
    ) {
        final Map<String, Schema> properties = schema.getProperties();
        if(properties == null) {
            return Map.of();
        }
        final Map<String, Object> example = new LinkedHashMap<>();
        properties.forEach((property, definition) -> {
            if(definition.getExample() != null) {
                example.put(property, definition.getExample());
            }
        });
        if(example.isEmpty()) {
            return Map.of();
        }
        if(name.endsWith(MODEL_SUFFIX)) {
            final String self = this.selfHref(this.relation(name, schemas), example.get("id"));
            example.put(LINKS, Map.of("self", Map.of("href", self)));
        }
        return example;
    }

    private String selfHref(final String rel, final Object id) {
        return "%s/%s/%s".formatted(BASE_URL, rel, id);
    }

    @SuppressWarnings("rawtypes")
    private Map<String, Object> pageExample(final String name, final Map<String, Schema> schemas) {
        final String              model   = name.substring(PAGED_PREFIX.length());
        final Object              item    = schemas.get(model).getExample();
        final String              rel     = this.relation(model, schemas);
        final Map<String, Object> example = new LinkedHashMap<>();
        example.put("_embedded", Map.of(rel, List.of(item)));
        final String self = "%s/%s?page=0&size=%d".formatted(BASE_URL, rel, PAGE_SIZE);
        example.put(LINKS, Map.of("self", Map.of("href", self)));
        final Map<String, Object> page = new LinkedHashMap<>();
        page.put("size", PAGE_SIZE);
        page.put("totalElements", 1);
        page.put("totalPages", 1);
        page.put("number", 0);
        example.put("page", page);
        return example;
    }

    @SuppressWarnings("rawtypes")
    private String relation(final String model, final Map<String, Schema> schemas) {
        final Schema<?> schema = schemas.get(model);
        final Object declared = schema == null || schema.getExtensions() == null ?
                                null : schema.getExtensions().get(COLLECTION_REL);
        if(declared != null) {
            return declared.toString();
        }
        return model.substring(0, model.length() - MODEL_SUFFIX.length()).toLowerCase() + "s";
    }

}
