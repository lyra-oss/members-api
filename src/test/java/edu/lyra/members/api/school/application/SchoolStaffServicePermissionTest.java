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

import static edu.lyra.members.api.config.security.Permission.SCHOOLS_READ;
import static edu.lyra.members.api.config.security.Permission.SCHOOLS_UPDATE;
import static edu.lyra.members.api.config.security.Permission.TEACHERS_READ;
import static edu.lyra.members.api.config.security.Permission.TEACHERS_UPDATE;
import static edu.lyra.members.api.config.security.PermissionRefusals.assertRefusedWithoutAnyOf;
import static org.mockito.Mockito.verifyNoInteractions;

class SchoolStaffServicePermissionTest
        extends SchoolServiceFixture {

    static Stream<Arguments> useCases() {
        final UUID id = UUID.randomUUID();
        final UseCases<SchoolServiceFixture> calls = new UseCases<>();
        return Stream.of(
                calls.useCase("assignTeacher", s -> s.staffCommands.assignTeacher(id, id), TEACHERS_UPDATE),
                calls.useCase("unassignTeacher", s -> s.staffCommands.unassignTeacher(id, id), TEACHERS_UPDATE),
                calls.useCase("findTeachers", s -> s.staffQueries.findTeachers(id, Pageable.ofSize(1)),
                        SCHOOLS_READ, TEACHERS_READ),
                calls.useCase("appointDirector", s -> s.staffCommands.appointDirector(id, id), SCHOOLS_UPDATE),
                calls.useCase("removeDirector", s -> s.staffCommands.removeDirector(id), SCHOOLS_UPDATE));
    }

    @ParameterizedTest
    @MethodSource("useCases")
    void refusesACallerWithoutItsPermissions(final Consumer<SchoolServiceFixture> call, final Permission[] required) {
        assertRefusedWithoutAnyOf(() -> call.accept(this), required);
        verifyNoInteractions(this.repository, this.views, this.staffMemberRepository, this.adultDirectory);
    }

}
