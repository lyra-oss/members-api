package edu.lyra.members.api.school.rest;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

import edu.lyra.members.api.config.web.CrudControllerFixture;
import edu.lyra.members.api.school.application.ClassroomCommandService;
import edu.lyra.members.api.school.application.ClassroomQueryService;
import edu.lyra.members.api.school.application.ClassroomView;
import edu.lyra.members.api.school.application.CreateClassroomCommand;
import edu.lyra.members.api.school.application.UpdateClassroomCommand;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.Mock;
import org.springframework.http.ResponseEntity;

import static org.mockito.Mockito.when;

class ClassroomControllerTest
        extends CrudControllerFixture<ClassroomView, ClassroomModel> {

    @Mock
    private ClassroomQueryService queries;

    @Mock
    private ClassroomCommandService commands;

    @Mock
    private ClassroomAdapter adapter;

    private ClassroomController controller;

    @BeforeEach
    void setUp() {
        this.controller = new ClassroomController(this.queries, this.commands, this.adapter);
    }

    @Override
    protected Reads<ClassroomView, ClassroomModel> reads() {
        return new Reads<>(
                () -> new ClassroomView(UUID.randomUUID(), 3, "A", null),
                ClassroomView::id,
                () -> new ClassroomModel(UUID.randomUUID(), 3, "A"),
                this.queries::findAll, this.queries::findById,
                this.adapter::toPagedModel, this.adapter::toModel,
                this.controller::findAll, this.controller::get);
    }

    @Override
    protected Writes writes() {
        return new Writes("/classrooms", this.commands::delete, this.controller::delete);
    }

    @Override
    protected ResponseEntity<ClassroomModel> createAnswering(final ClassroomView view) {
        final ClassroomRequest request = new ClassroomRequest(3, "A", UUID.randomUUID(), null);
        final CreateClassroomCommand command = new CreateClassroomCommand(3, "A", UUID.randomUUID(), null);
        when(this.adapter.toCommand(request)).thenReturn(command);
        when(this.commands.create(command)).thenReturn(view);
        return this.controller.create(request);
    }

    @Override
    protected Function<UUID, ResponseEntity<Void>> updateFinding(final UUID id, final UUID missing,
            final ClassroomView view) {
        final ClassroomPatchRequest request = new ClassroomPatchRequest(4, "B");
        final UpdateClassroomCommand command = new UpdateClassroomCommand(4, "B");
        when(this.adapter.toCommand(request)).thenReturn(command);
        when(this.commands.update(id, command)).thenReturn(Optional.of(view));
        when(this.commands.update(missing, command)).thenReturn(Optional.empty());
        return target -> this.controller.update(target, request);
    }

}
