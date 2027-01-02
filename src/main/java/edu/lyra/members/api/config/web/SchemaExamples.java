package edu.lyra.members.api.config.web;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import io.swagger.v3.oas.models.media.Schema;

/**
 * Writes the examples of {@link OpenApiExamplesConfiguration} into the schemas of a description.
 *
 * @param baseUrl what the links in the examples start with
 * @param schemas the schemas, by name
 *
 * @author Esteban Cristóbal Rodríguez
 */
@SuppressWarnings("rawtypes")
record SchemaExamples(
        String baseUrl,
        Map<String, Schema> schemas
) {

    private static final String MODEL_SUFFIX = "Model";
    private static final String PAGED_PREFIX = "PagedModel";
    private static final String LINKS        = "_links";
    private static final String ROOT_MODEL   = "RootModel";
    private static final int    PAGE_SIZE    = 20;

    void add() {
        this.schemas.forEach((name, schema) -> {
            if(! name.startsWith(PAGED_PREFIX) && ! ROOT_MODEL.equals(name)) {
                setIfPresent(schema, this.objectExample(name, schema));
            }
        });
        this.schemas.forEach((name, schema) -> {
            if(name.startsWith(PAGED_PREFIX)) {
                setIfPresent(schema, this.pageExample(name));
            }
        });
        // The entry point has no properties of its own, only links - one to every collection, which are exactly the
        // ones the paged models above are named after.
        final Schema root = this.schemas.get(ROOT_MODEL);
        if(root != null) {
            root.setExample(this.rootExample());
        }
        this.schemas.values().stream().filter(schema -> schema.getExtensions() != null)
                    .forEach(schema -> schema.getExtensions().remove(CollectionRelation.EXTENSION));
    }

    // A schema with nothing to show gets no example at all, rather than an explicit "example": null.
    private static void setIfPresent(final Schema schema, final Map<String, Object> example) {
        if(! example.isEmpty()) {
            schema.setExample(example);
        }
    }

    private Map<String, Object> rootExample() {
        final Map<String, Object> links = new LinkedHashMap<>();
        this.schemas.keySet().stream().filter(name -> name.startsWith(PAGED_PREFIX))
                    .map(name -> CollectionRelation.of(name.substring(PAGED_PREFIX.length()), this.schemas)).sorted()
                    .forEach(rel -> links.put(rel, Map.of("href", "%s/%s".formatted(this.baseUrl, rel))));
        return Map.of(LINKS, links);
    }

    private Map<String, Object> objectExample(final String name, final Schema<?> schema) {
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
            final String rel = CollectionRelation.of(name, this.schemas);
            example.put(LINKS, self("%s/%s/%s".formatted(this.baseUrl, rel, example.get("id"))));
        }
        return example;
    }

    private Map<String, Object> pageExample(final String name) {
        final String              model   = name.substring(PAGED_PREFIX.length());
        final String              rel     = CollectionRelation.of(model, this.schemas);
        final Map<String, Object> example = new LinkedHashMap<>();
        final Schema<?>           item    = Objects.requireNonNull(this.schemas.get(model), model);
        example.put("_embedded", Map.of(rel, List.of(item.getExample())));
        example.put(LINKS, self(String.format(Locale.ROOT, "%s/%s?page=0&size=%d", this.baseUrl, rel, PAGE_SIZE)));
        final Map<String, Object> page = new LinkedHashMap<>();
        page.put("size", PAGE_SIZE);
        page.put("totalElements", 1);
        page.put("totalPages", 1);
        page.put("number", 0);
        example.put("page", page);
        return example;
    }

    private static Map<String, Object> self(final String href) {
        return Map.of("self", Map.of("href", href));
    }

}
