package edu.lyra.members.api.adult.application;

import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;

import edu.lyra.members.api.config.security.Permission;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.data.domain.Pageable;

import static edu.lyra.members.api.config.security.Permission.ADULTS_READ;
import static edu.lyra.members.api.config.security.Permission.PARENTS_CREATE;
import static edu.lyra.members.api.config.security.Permission.PARENTS_DELETE;
import static edu.lyra.members.api.config.security.Permission.PARENTS_READ;
import static edu.lyra.members.api.config.security.Permission.PARENTS_UPDATE;
import static edu.lyra.members.api.config.security.PermissionRefusals.assertRefusedWithoutAnyOf;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;
import static org.mockito.Mockito.verifyNoInteractions;

class ParentServicePermissionTest
        extends ParentServiceFixture {

    static Stream<Arguments> useCases() {
        final UUID id = UUID.randomUUID();
        return Stream.of(
                useCase("findById", s -> s.queries.findById(id), PARENTS_READ),
                useCase("findAll", s -> s.queries.findAll(Pageable.ofSize(1)), PARENTS_READ, ADULTS_READ),
                useCase("register",
                        s -> s.commands.register(new RegisterAdultCommand("Marta", "Ibáñez", "marta@example.com")),
                        PARENTS_CREATE),
                useCase("update", s -> s.commands.update(id, new UpdateAdultCommand("Marta", null, null)),
                        PARENTS_UPDATE),
                useCase("delete", s -> s.commands.delete(id), PARENTS_DELETE));
    }

    private static Arguments useCase(
            final String method,
            final Consumer<ParentServiceFixture> call,
            final Permission... required
    ) {
        return argumentSet(method, call, required);
    }

    @ParameterizedTest
    @MethodSource("useCases")
    void refusesACallerWithoutItsPermissions(final Consumer<ParentServiceFixture> call, final Permission[] required) {
        assertRefusedWithoutAnyOf(() -> call.accept(this), required);
        verifyNoInteractions(this.adultRepository, this.views);
    }

}
