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
import static edu.lyra.members.api.config.security.Permission.SCHOOLS_CREATE;
import static edu.lyra.members.api.config.security.Permission.SCHOOLS_DELETE;
import static edu.lyra.members.api.config.security.Permission.SCHOOLS_READ;
import static edu.lyra.members.api.config.security.Permission.SCHOOLS_UPDATE;
import static edu.lyra.members.api.config.security.Permission.TEACHERS_READ;
import static edu.lyra.members.api.config.security.PermissionRefusals.assertRefusedWithoutAnyOf;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;
import static org.mockito.Mockito.verifyNoInteractions;

class SchoolServicePermissionTest
        extends SchoolServiceFixture {

    static Stream<Arguments> useCases() {
        final UUID id = UUID.randomUUID();
        return Stream.of(
                useCase("findById", s -> s.queries.findById(id), SCHOOLS_READ),
                useCase("findAll", s -> s.queries.findAll(Pageable.ofSize(1)), SCHOOLS_READ),
                useCase("findByTeacher", s -> s.queries.findByTeacher(id), TEACHERS_READ, SCHOOLS_READ),
                useCase("findByClassroom", s -> s.queries.findByClassroom(id), CLASSROOMS_READ, SCHOOLS_READ),
                useCase("create", s -> s.commands.create(new SchoolCommand("Lyra")), SCHOOLS_CREATE),
                useCase("update", s -> s.commands.update(id, new SchoolCommand("Lyra")), SCHOOLS_UPDATE),
                useCase("delete", s -> s.commands.delete(id), SCHOOLS_DELETE));
    }

    private static Arguments useCase(
            final String method,
            final Consumer<SchoolServiceFixture> call,
            final Permission... required
    ) {
        return argumentSet(method, call, required);
    }

    @ParameterizedTest
    @MethodSource("useCases")
    void refusesACallerWithoutItsPermissions(final Consumer<SchoolServiceFixture> call, final Permission[] required) {
        assertRefusedWithoutAnyOf(() -> call.accept(this), required);
        verifyNoInteractions(this.repository, this.staffMemberRepository, this.classroomRepository);
    }

}
