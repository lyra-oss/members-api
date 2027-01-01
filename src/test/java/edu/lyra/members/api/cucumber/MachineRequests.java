package edu.lyra.members.api.cucumber;

import java.util.Map;
import java.util.UUID;

import lombok.experimental.UtilityClass;
import org.jspecify.annotations.Nullable;

/**
 * The writes of the scenarios of an application's calls. Each body is valid, so that what refuses the request is who
 * asks.
 */
@UtilityClass
class MachineRequests {

    private static final Map<String, Object> PERSON =
            Map.of("name", "Pablo", "surname", "Garcia", "mail", "pablo@example.com");
    private static final Map<String, Object> RENAMED = Map.of("surname", "Garcia");

    /**
     * @param method the HTTP method
     * @param path   the path, with its placeholders
     * @param school the school that a new classroom belongs to
     *
     * @return the body of the request, or {@code null} if it takes none
     */
    static @Nullable Object body(final String method, final String path, final UUID school) {
        return switch(method) {
            case "POST" -> creation(path, school);
            case "PATCH" -> path.startsWith("/schools") ? Map.of("name", "Another school")
                                                        : path.startsWith("/classrooms") ? Map.of("group", "C")
                                                                                         : RENAMED;
            default -> null;
        };
    }

    private static Object creation(final String path, final UUID school) {
        return switch(path) {
            case "/schools" -> Map.of("name", "Another school");
            case "/classrooms" -> Map.of("course", 2, "group", "B", "school", school);
            case "/kids" -> Map.of("name", "Nora", "surname", "Garcia", "birthdate", "2020-01-01");
            default -> PERSON;
        };
    }

}
