package edu.lyra.members.api.adult.rest;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

import edu.lyra.members.api.adult.application.AdultView;
import edu.lyra.members.api.adult.application.RegisterAdultCommand;
import edu.lyra.members.api.adult.application.TeacherCommandService;
import edu.lyra.members.api.adult.application.TeacherQueryService;
import edu.lyra.members.api.adult.application.UpdateAdultCommand;
import edu.lyra.members.api.config.web.CrudControllerFixture;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.Mock;
import org.springframework.http.ResponseEntity;

import static org.mockito.Mockito.when;

class TeacherControllerTest
        extends CrudControllerFixture<AdultView, TeacherModel> {

    @Mock
    private TeacherQueryService queries;

    @Mock
    private TeacherCommandService commands;

    @Mock
    private TeacherAdapter adapter;

    private TeacherController controller;

    @BeforeEach
    void setUp() {
        this.controller = new TeacherController(this.queries, this.commands, this.adapter);
    }

    @Override
    protected Reads<AdultView, TeacherModel> reads() {
        return new Reads<>(
                () -> new AdultView(UUID.randomUUID(), "Marta", "Ibáñez", "marta.ibanez@example.com"),
                AdultView::id,
                () -> new TeacherModel(UUID.randomUUID(), "Marta", "Ibáñez", "marta.ibanez@example.com"),
                this.queries::findAll, this.queries::findById,
                this.adapter::toPagedModel, this.adapter::toModel,
                this.controller::findAll, this.controller::get);
    }

    @Override
    protected Writes writes() {
        return new Writes("/teachers", this.commands::delete, this.controller::delete);
    }

    @Override
    protected ResponseEntity<TeacherModel> createAnswering(final AdultView view) {
        final TeacherRequest request = new TeacherRequest("Marta", "Ibáñez", "marta.ibanez@example.com");
        final RegisterAdultCommand command =
                new RegisterAdultCommand("Marta", "Ibáñez", "marta.ibanez@example.com");
        when(this.adapter.toCommand(request)).thenReturn(command);
        when(this.commands.register(command)).thenReturn(view);
        return this.controller.create(request);
    }

    @Override
    protected Function<UUID, ResponseEntity<Void>> updateFinding(final UUID id, final UUID missing,
            final AdultView view) {
        final TeacherPatchRequest request = new TeacherPatchRequest(null, "Ruiz", null);
        final UpdateAdultCommand command = new UpdateAdultCommand(null, "Ruiz", null);
        when(this.adapter.toCommand(request)).thenReturn(command);
        when(this.commands.update(id, command)).thenReturn(Optional.of(view));
        when(this.commands.update(missing, command)).thenReturn(Optional.empty());
        return target -> this.controller.update(target, request);
    }

}
