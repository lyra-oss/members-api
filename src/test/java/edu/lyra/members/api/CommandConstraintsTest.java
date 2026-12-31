package edu.lyra.members.api;

import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import jakarta.validation.Constraint;
import jakarta.validation.constraints.NotNull;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.util.ClassUtils;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A REST request and the command it becomes declare the same rules: the request's answer the client field by field and
 * describe the API, and the command's hold for every other caller. A rule added to one alone would let one of them by.
 */
class CommandConstraintsTest {

    @ParameterizedTest
    @CsvSource({
            "adult.rest.ParentRequest, adult.application.RegisterAdultCommand",
            "adult.rest.TeacherRequest, adult.application.RegisterAdultCommand",
            "adult.rest.ParentPatchRequest, adult.application.UpdateAdultCommand",
            "adult.rest.TeacherPatchRequest, adult.application.UpdateAdultCommand",
            "school.rest.SchoolRequest, school.application.SchoolCommand",
            "school.rest.ClassroomRequest, school.application.CreateClassroomCommand",
            "school.rest.ClassroomPatchRequest, school.application.UpdateClassroomCommand",
            "kid.rest.KidRequest, kid.application.CreateKidCommand",
            "kid.rest.KidPatchRequest, kid.application.UpdateKidCommand"
    })
    void theRequestAndItsCommandHaveTheSameConstraints(final String request, final String command) {
        assertThat(constraintsOf(command)).isEqualTo(constraintsOf(request));
    }

    private static Map<String, Object> constraintsOf(final String name) {
        final Class<?> type = ClassUtils.resolveClassName("edu.lyra.members.api." + name, null);
        return Stream.of(type.getDeclaredFields()).filter(field -> ! field.isSynthetic()).collect(Collectors.toMap(
                Field::getName, field -> Arrays.stream(field.getAnnotations())
                        .filter(annotation -> isRule(annotation, field.getType()))
                        .collect(Collectors.toSet())));
    }

    // A primitive cannot be null, so its command does not say that it must not be.
    private static boolean isRule(final Annotation annotation, final Class<?> type) {
        final boolean constraint = annotation.annotationType().isAnnotationPresent(Constraint.class);
        final boolean required   = annotation instanceof NotNull;
        return constraint && ! (required && (type.isPrimitive() || type == Integer.class));
    }

}
