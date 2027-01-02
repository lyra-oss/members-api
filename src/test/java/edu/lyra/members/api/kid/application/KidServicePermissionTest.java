package edu.lyra.members.api.kid.application;

import java.time.LocalDate;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;

import edu.lyra.members.api.config.security.Permission;
import edu.lyra.members.api.config.security.UseCases;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.data.domain.Pageable;

import static edu.lyra.members.api.config.security.Permission.KIDS_CREATE;
import static edu.lyra.members.api.config.security.Permission.KIDS_DELETE;
import static edu.lyra.members.api.config.security.Permission.KIDS_READ;
import static edu.lyra.members.api.config.security.Permission.KIDS_UPDATE;
import static edu.lyra.members.api.config.security.PermissionRefusals.assertRefusedWithoutAnyOf;
import static org.mockito.Mockito.verifyNoInteractions;

class KidServicePermissionTest
        extends KidServiceFixture {

    static Stream<Arguments> useCases() {
        final UUID id = UUID.randomUUID();
        final UseCases<KidServiceFixture> calls = new UseCases<>();
        return Stream.of(
                calls.useCase("findById", s -> s.queries.findById(id), KIDS_READ),
                calls.useCase("findAll", s -> s.queries.findAll(Pageable.ofSize(1)), KIDS_READ),
                calls.useCase("create", s -> s.commands.create(
                                new CreateKidCommand("Alicia", "Cristóbal", LocalDate.of(2019, 1, 1))),
                        KIDS_CREATE),
                calls.useCase("update", s -> s.commands.update(id,
                                new UpdateKidCommand("Alicia", null, null, null, null)),
                        KIDS_UPDATE),
                calls.useCase("delete", s -> s.commands.delete(id), KIDS_DELETE));
    }

    @ParameterizedTest
    @MethodSource("useCases")
    void refusesACallerWithoutItsPermissions(final Consumer<KidServiceFixture> call, final Permission[] required) {
        assertRefusedWithoutAnyOf(() -> call.accept(this), required);
        verifyNoInteractions(this.kidRepository, this.views);
    }

}
