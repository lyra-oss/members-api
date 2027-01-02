package edu.lyra.members.api.school.application;

import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;

import edu.lyra.members.api.config.security.Permission;
import edu.lyra.members.api.config.security.UseCases;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.data.domain.Pageable;

import static edu.lyra.members.api.config.security.Permission.CLASSROOMS_CREATE;
import static edu.lyra.members.api.config.security.Permission.CLASSROOMS_DELETE;
import static edu.lyra.members.api.config.security.Permission.CLASSROOMS_READ;
import static edu.lyra.members.api.config.security.Permission.CLASSROOMS_UPDATE;
import static edu.lyra.members.api.config.security.Permission.SCHOOLS_READ;
import static edu.lyra.members.api.config.security.PermissionRefusals.assertRefusedWithoutAnyOf;
import static org.mockito.Mockito.verifyNoInteractions;

class ClassroomServicePermissionTest
        extends ClassroomServiceFixture {

    static Stream<Arguments> useCases() {
        final UUID id = UUID.randomUUID();
        final UseCases<ClassroomServiceFixture> calls = new UseCases<>();
        return Stream.of(
                calls.useCase("findById", s -> s.queries.findById(id), CLASSROOMS_READ),
                calls.useCase("findAll", s -> s.queries.findAll(Pageable.ofSize(1)), CLASSROOMS_READ),
                calls.useCase("findBySchool", s -> s.queries.findBySchool(id, Pageable.ofSize(1)),
                        SCHOOLS_READ, CLASSROOMS_READ),
                calls.useCase("create", s -> s.commands.create(new CreateClassroomCommand(1, "A", id, null)),
                        CLASSROOMS_CREATE),
                calls.useCase("update", s -> s.commands.update(id, new UpdateClassroomCommand(2, null)),
                        CLASSROOMS_UPDATE),
                calls.useCase("delete", s -> s.commands.delete(id), CLASSROOMS_DELETE));
    }

    @ParameterizedTest
    @MethodSource("useCases")
    void refusesACallerWithoutItsPermissions(final Consumer<ClassroomServiceFixture> call,
                                            final Permission[] required) {
        assertRefusedWithoutAnyOf(() -> call.accept(this), required);
        verifyNoInteractions(this.classroomRepository, this.schoolRepository, this.views, this.schools);
    }

}
