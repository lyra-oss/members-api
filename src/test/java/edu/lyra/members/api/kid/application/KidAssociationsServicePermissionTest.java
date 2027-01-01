package edu.lyra.members.api.kid.application;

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
import static edu.lyra.members.api.config.security.Permission.KIDS_READ;
import static edu.lyra.members.api.config.security.Permission.PARENTS_READ;
import static edu.lyra.members.api.config.security.Permission.PARENTS_UPDATE;
import static edu.lyra.members.api.config.security.PermissionRefusals.assertRefusedWithoutAnyOf;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;
import static org.mockito.Mockito.verifyNoInteractions;

class KidAssociationsServicePermissionTest
        extends KidServiceFixture {

    static Stream<Arguments> useCases() {
        final UUID id = UUID.randomUUID();
        return Stream.of(
                useCase("findByParent", s -> s.associationsQueries.findByParent(id, Pageable.ofSize(1)),
                        PARENTS_READ, KIDS_READ),
                useCase("bindParent", s -> s.associationsCommands.bindParent(id, id), PARENTS_UPDATE),
                useCase("enroll", s -> s.associationsCommands.enroll(id, id), CLASSROOMS_UPDATE),
                useCase("unenroll", s -> s.associationsCommands.unenroll(id, id), CLASSROOMS_UPDATE),
                useCase("findByClassroom", s -> s.associationsQueries.findByClassroom(id, id, Pageable.ofSize(1)),
                        CLASSROOMS_READ, KIDS_READ));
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
        verifyNoInteractions(this.kidRepository, this.views, this.adultDirectory, this.classroomDirectory);
    }

}
