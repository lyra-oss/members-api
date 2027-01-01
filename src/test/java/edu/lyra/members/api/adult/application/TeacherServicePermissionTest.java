package edu.lyra.members.api.adult.application;

import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;

import edu.lyra.members.api.config.security.Permission;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.data.domain.Pageable;

import static edu.lyra.members.api.config.security.Permission.TEACHERS_CREATE;
import static edu.lyra.members.api.config.security.Permission.TEACHERS_DELETE;
import static edu.lyra.members.api.config.security.Permission.TEACHERS_READ;
import static edu.lyra.members.api.config.security.Permission.TEACHERS_UPDATE;
import static edu.lyra.members.api.config.security.PermissionRefusals.assertRefusedWithoutAnyOf;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;
import static org.mockito.Mockito.verifyNoInteractions;

class TeacherServicePermissionTest
        extends TeacherServiceFixture {

    static Stream<Arguments> useCases() {
        final UUID id = UUID.randomUUID();
        return Stream.of(
                useCase("findById", s -> s.queries.findById(id), TEACHERS_READ),
                useCase("findAll", s -> s.queries.findAll(Pageable.ofSize(1)), TEACHERS_READ),
                useCase("register",
                        s -> s.commands.register(new RegisterAdultCommand("Marta", "Ibáñez", "marta@example.com")),
                        TEACHERS_CREATE),
                useCase("update", s -> s.commands.update(id, new UpdateAdultCommand("Marta", null, null)),
                        TEACHERS_UPDATE),
                useCase("delete", s -> s.commands.delete(id), TEACHERS_DELETE));
    }

    private static Arguments useCase(
            final String method,
            final Consumer<TeacherServiceFixture> call,
            final Permission... required
    ) {
        return argumentSet(method, call, required);
    }

    @ParameterizedTest
    @MethodSource("useCases")
    void refusesACallerWithoutItsPermissions(final Consumer<TeacherServiceFixture> call, final Permission[] required) {
        assertRefusedWithoutAnyOf(() -> call.accept(this), required);
        verifyNoInteractions(this.adultRepository, this.views);
    }

}
