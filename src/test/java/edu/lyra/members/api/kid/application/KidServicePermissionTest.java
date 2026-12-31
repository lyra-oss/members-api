package edu.lyra.members.api.kid.application;

import java.time.LocalDate;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;

import edu.lyra.members.api.config.security.Permission;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.data.domain.Pageable;

import static edu.lyra.members.api.config.security.Permission.KIDS_CREATE;
import static edu.lyra.members.api.config.security.Permission.KIDS_DELETE;
import static edu.lyra.members.api.config.security.Permission.KIDS_READ;
import static edu.lyra.members.api.config.security.Permission.KIDS_UPDATE;
import static edu.lyra.members.api.config.security.PermissionRefusals.assertRefusedWithoutAnyOf;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;
import static org.mockito.Mockito.verifyNoInteractions;

class KidServicePermissionTest
        extends KidServiceFixture {

    static Stream<Arguments> useCases() {
        final UUID id = UUID.randomUUID();
        return Stream.of(
                useCase("findById", s -> s.queries.findById(id), KIDS_READ),
                useCase("findAll", s -> s.queries.findAll(Pageable.ofSize(1)), KIDS_READ),
                useCase("create", s -> s.commands.create(new CreateKidCommand("Alicia", "Cristóbal", LocalDate.of(2019, 1, 1))), KIDS_CREATE),
                useCase("update", s -> s.commands.update(id, new UpdateKidCommand("Alicia", null, null, null, null)), KIDS_UPDATE),
                useCase("delete", s -> s.commands.delete(id), KIDS_DELETE));
    }

    private static Arguments useCase(
            final String method,
            final Consumer<KidServiceFixture> call,
            final Permission... required
    ) {
        return argumentSet(method, call, required);
    }

    @ParameterizedTest
    @MethodSource("useCases")
    void refusesACallerWithoutItsPermissions(final Consumer<KidServiceFixture> call, final Permission[] required) {
        assertRefusedWithoutAnyOf(() -> call.accept(this), required);
        verifyNoInteractions(this.kidRepository, this.views);
    }

}
