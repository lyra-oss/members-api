package edu.lyra.members.api.adult.rest;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

import edu.lyra.members.api.adult.application.AdultView;
import edu.lyra.members.api.adult.application.ParentCommandService;
import edu.lyra.members.api.adult.application.ParentQueryService;
import edu.lyra.members.api.adult.application.RegisterAdultCommand;
import edu.lyra.members.api.adult.application.UpdateAdultCommand;
import edu.lyra.members.api.config.web.CrudControllerFixture;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.Mock;
import org.springframework.http.ResponseEntity;

import static org.mockito.Mockito.when;

class ParentControllerTest
        extends CrudControllerFixture<AdultView, ParentModel> {

    @Mock
    private ParentQueryService queries;

    @Mock
    private ParentCommandService commands;

    @Mock
    private ParentAdapter adapter;

    private ParentController controller;

    @BeforeEach
    void setUp() {
        this.controller = new ParentController(this.queries, this.commands, this.adapter);
    }

    @Override
    protected Reads<AdultView, ParentModel> reads() {
        return new Reads<>(
                () -> new AdultView(UUID.randomUUID(), "Marta", "Ibáñez", "marta.ibanez@example.com"),
                AdultView::id,
                () -> new ParentModel(UUID.randomUUID(), "Marta", "Ibáñez", "marta.ibanez@example.com"),
                this.queries::findAll, this.queries::findById,
                this.adapter::toPagedModel, this.adapter::toModel,
                this.controller::findAll, this.controller::get);
    }

    @Override
    protected Writes writes() {
        return new Writes("/parents", this.commands::delete, this.controller::delete);
    }

    @Override
    protected ResponseEntity<ParentModel> createAnswering(final AdultView view) {
        final ParentRequest request = new ParentRequest("Marta", "Ibáñez", "marta.ibanez@example.com");
        final RegisterAdultCommand command =
                new RegisterAdultCommand("Marta", "Ibáñez", "marta.ibanez@example.com");
        when(this.adapter.toCommand(request)).thenReturn(command);
        when(this.commands.register(command)).thenReturn(view);
        return this.controller.create(request);
    }

    @Override
    protected Function<UUID, ResponseEntity<Void>> updateFinding(final UUID id, final UUID missing,
            final AdultView view) {
        final ParentPatchRequest request = new ParentPatchRequest(null, "Ruiz", null);
        final UpdateAdultCommand command = new UpdateAdultCommand(null, "Ruiz", null);
        when(this.adapter.toCommand(request)).thenReturn(command);
        when(this.commands.update(id, command)).thenReturn(Optional.of(view));
        when(this.commands.update(missing, command)).thenReturn(Optional.empty());
        return target -> this.controller.update(target, request);
    }

}
