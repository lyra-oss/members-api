package edu.lyra.members.api.school.application;

import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;

import edu.lyra.members.api.config.security.Permission;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.data.domain.Pageable;

import static edu.lyra.members.api.config.security.Permission.CLASSROOMS_READ;
import static edu.lyra.members.api.config.security.Permission.CLASSROOMS_UPDATE;
import static edu.lyra.members.api.config.security.Permission.TEACHERS_READ;
import static edu.lyra.members.api.config.security.PermissionRefusals.assertRefusedWithoutAnyOf;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;
import static org.mockito.Mockito.verifyNoInteractions;

class ClassroomStaffServicePermissionTest
        extends ClassroomServiceFixture {

    static Stream<Arguments> useCases() {
        final UUID id = UUID.randomUUID();
        return Stream.of(
                useCase("addTeacher", s -> s.staffCommands.addTeacher(id, id), CLASSROOMS_UPDATE),
                useCase("setTutor", s -> s.staffCommands.setTutor(id, id), CLASSROOMS_UPDATE),
                useCase("findTeachers", s -> s.staffQueries.findTeachers(id, Pageable.ofSize(1)),
                        CLASSROOMS_READ, TEACHERS_READ),
                useCase("removeTeacher", s -> s.staffCommands.removeTeacher(id, id), CLASSROOMS_UPDATE),
                useCase("removeTutor", s -> s.staffCommands.removeTutor(id), CLASSROOMS_UPDATE));
    }

    private static Arguments useCase(
            final String method,
            final Consumer<ClassroomServiceFixture> call,
            final Permission... required
    ) {
        return argumentSet(method, call, required);
    }

    @ParameterizedTest
    @MethodSource("useCases")
    void refusesACallerWithoutItsPermissions(final Consumer<ClassroomServiceFixture> call,
                                             final Permission[] required) {
        assertRefusedWithoutAnyOf(() -> call.accept(this), required);
        verifyNoInteractions(this.classroomRepository, this.views, this.adultDirectory);
    }

}
