package edu.lyra.members.api.config.web;

import java.util.LinkedHashMap;
import java.util.Map;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OpenApiExamplesConfigurationTest {

    private static final String REL = "x-collection-rel";

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static Schema model(final String relation) {
        final Schema<Object> id = new StringSchema().example("42");
        final Schema         model = new ObjectSchema().addProperty("id", id);
        if(relation != null) {
            model.addExtension(REL, relation);
        }
        return model;
    }

    @SuppressWarnings("rawtypes")
    private static OpenAPI describe(final String relation) {
        final Map<String, Schema> schemas = new LinkedHashMap<>();
        schemas.put("TeacherSummaryModel", model(relation));
        schemas.put("PagedModelTeacherSummaryModel", new ObjectSchema());
        schemas.put("RootModel", new ObjectSchema());
        return withExamples(schemas);
    }

    @SuppressWarnings("rawtypes")
    private static OpenAPI withExamples(final Map<String, Schema> schemas) {
        final OpenAPI api = new OpenAPI().components(new Components().schemas(schemas));
        // A version that no build has: the links follow the configured path, whatever it is.
        new OpenApiExamplesConfiguration().schemaExamples(new ApiBasePath("/v7")).customise(api);
        return api;
    }

    @Test
    void aModelThatDeclaresItsRelationUsesItInEveryLinkOfItsExamples() {
        final OpenAPI api = describe("teachers");
        final String  all = api.getComponents().getSchemas().values().stream()
                               .map(schema -> String.valueOf(schema.getExample())).reduce("", String::concat);
        assertThat(all).contains("http://localhost/v7/teachers/42", "http://localhost/v7/teachers?page=0&size=20",
                                 "teachers=[{")
                       .doesNotContain("teachersummary");
    }

    @Test
    void theEntryPointLinksToEveryCollection() {
        final OpenAPI api = describe("teachers");
        assertThat(api.getComponents().getSchemas().get("RootModel").getExample())
                .isEqualTo(Map.of("_links", Map.of("teachers", Map.of("href", "http://localhost/v7/teachers"))));
    }

    @Test
    void theRelationExtensionIsNotLeftInTheDescription() {
        final OpenAPI api = describe("teachers");
        assertThat(api.getComponents().getSchemas().get("TeacherSummaryModel").getExtensions())
                .doesNotContainKey(REL);
    }

    @Test
    void aModelWithoutOneFallsBackToItsPluralisedName() {
        final OpenAPI api = describe(null);
        assertThat(String.valueOf(api.getComponents().getSchemas().get("PagedModelTeacherSummaryModel").getExample()))
                .contains("http://localhost/v7/teachersummarys?page=0&size=20");
    }

    @Test
    void aSchemaWithNothingToShowGetsNoExample() {
        final OpenAPI api = withExamples(Map.of(
                "Empty", new ObjectSchema(),
                "Undocumented", new ObjectSchema().addProperty("name", new StringSchema())));

        assertThat(api.getComponents().getSchemas().values()).extracting(Schema::getExample).containsOnlyNulls();
    }

    @Test
    void anObjectThatIsNoModelHasNoLinkToItself() {
        final OpenAPI api = withExamples(Map.of("TeacherRequest", model(null)));

        assertThat(api.getComponents().getSchemas().get("TeacherRequest").getExample()).isEqualTo(Map.of("id", "42"));
    }

}
