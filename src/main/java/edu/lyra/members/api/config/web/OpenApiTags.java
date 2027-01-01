package edu.lyra.members.api.config.web;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import io.swagger.v3.oas.models.tags.Tag;
import lombok.experimental.UtilityClass;
import org.springframework.web.method.HandlerMethod;

/**
 * The tags the operations are grouped under, one per resource.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@UtilityClass
class OpenApiTags {

    private static final Map<String, Tag> TAGS = tags();

    static List<Tag> all() {
        return TAGS.values().stream().toList();
    }

    /**
     * Groups every operation under the resource its controller serves, named after the controller
     * ({@code <Resource>Controller} or {@code <Resource>AssociationsController}) - so a controller serving a
     * sub-resource, like {@code /schools/{schoolId}/classrooms}, is listed with the classrooms it returns rather than
     * the schools it is nested under, wherever that controller's package is.
     */
    static Tag of(final HandlerMethod handlerMethod) {
        final String controller = handlerMethod.getBeanType().getSimpleName();
        final String resource   = controller.replaceFirst("(Associations)?Controller$", "");
        return Objects.requireNonNull(TAGS.get(resource.toLowerCase(Locale.ROOT)),
                                      () -> "%s has no tag here".formatted(controller));
    }

    private static Map<String, Tag> tags() {
        final Map<String, Tag> tags = new LinkedHashMap<>();
        tags.put("root", new Tag().name("Root").description("Entry point listing links to every collection"));
        tags.put("school", new Tag().name("Schools").description("Schools that group classrooms and teachers"));
        tags.put("teacher", new Tag().name("Teachers").description(
                "Teachers, each working at one school at most. Only an admin or the teacher changes or deletes one."));
        tags.put("parent", new Tag().name("Parents").description(
                "Parents, linked to the kids they look after. Only an admin or the parent sees, changes or deletes " +
                "one."));
        tags.put("kid", new Tag().name("Kids").description(
                "Kids, linked to a parent and enrolled in a classroom; a caller only sees the kids their role allows"));
        tags.put("classroom", new Tag().name("Classrooms").description(
                "Classrooms of a school, with their teachers, tutor and enrolled kids"));
        tags.put("adult", new Tag().name("Adults").description(
                "People known to the system, and the parent and teacher roles an admin can grant or revoke"));
        return tags;
    }

}
