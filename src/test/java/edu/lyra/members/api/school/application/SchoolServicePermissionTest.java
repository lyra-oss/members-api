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

import static edu.lyra.members.api.config.security.Permission.CLASSROOMS_READ;
import static edu.lyra.members.api.config.security.Permission.SCHOOLS_CREATE;
import static edu.lyra.members.api.config.security.Permission.SCHOOLS_DELETE;
import static edu.lyra.members.api.config.security.Permission.SCHOOLS_READ;
import static edu.lyra.members.api.config.security.Permission.SCHOOLS_UPDATE;
import static edu.lyra.members.api.config.security.Permission.TEACHERS_READ;
import static edu.lyra.members.api.config.security.PermissionRefusals.assertRefusedWithoutAnyOf;
import static org.mockito.Mockito.verifyNoInteractions;

class SchoolServicePermissionTest
        extends SchoolServiceFixture {

    static Stream<Arguments> useCases() {
        final UUID id = UUID.randomUUID();
        final UseCases<SchoolServiceFixture> calls = new UseCases<>();
        return Stream.of(
                calls.useCase("findById", s -> s.queries.findById(id), SCHOOLS_READ),
                calls.useCase("findAll", s -> s.queries.findAll(Pageable.ofSize(1)), SCHOOLS_READ),
                calls.useCase("findByTeacher", s -> s.queries.findByTeacher(id), TEACHERS_READ, SCHOOLS_READ),
                calls.useCase("findByClassroom", s -> s.queries.findByClassroom(id), CLASSROOMS_READ, SCHOOLS_READ),
                calls.useCase("create", s -> s.commands.create(new SchoolCommand("Lyra")), SCHOOLS_CREATE),
                calls.useCase("update", s -> s.commands.update(id, new SchoolCommand("Lyra")), SCHOOLS_UPDATE),
                calls.useCase("delete", s -> s.commands.delete(id), SCHOOLS_DELETE));
    }

    @ParameterizedTest
    @MethodSource("useCases")
    void refusesACallerWithoutItsPermissions(final Consumer<SchoolServiceFixture> call, final Permission[] required) {
        assertRefusedWithoutAnyOf(() -> call.accept(this), required);
        verifyNoInteractions(this.repository, this.staffMemberRepository, this.views);
    }

}
