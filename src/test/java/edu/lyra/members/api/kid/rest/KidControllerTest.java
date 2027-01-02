package edu.lyra.members.api.kid.rest;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

import edu.lyra.members.api.config.web.CrudControllerFixture;
import edu.lyra.members.api.kid.application.CreateKidCommand;
import edu.lyra.members.api.kid.application.KidCommandService;
import edu.lyra.members.api.kid.application.KidQueryService;
import edu.lyra.members.api.kid.application.KidView;
import edu.lyra.members.api.kid.application.UpdateKidCommand;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.Mock;
import org.springframework.http.ResponseEntity;

import static org.mockito.Mockito.when;

class KidControllerTest
        extends CrudControllerFixture<KidView, KidModel> {

    @Mock
    private KidQueryService queries;

    @Mock
    private KidCommandService commands;

    @Mock
    private KidAdapter adapter;

    private KidController controller;

    @BeforeEach
    void setUp() {
        this.controller = new KidController(this.queries, this.commands, this.adapter);
    }

    @Override
    protected Reads<KidView, KidModel> reads() {
        return new Reads<>(
                () -> new KidView(UUID.randomUUID(), "Alicia", "Cristóbal", LocalDate.of(2019, 12, 12),
                                  UUID.randomUUID(),
                                  null),
                KidView::id,
                () -> new KidModel(UUID.randomUUID(), "Alicia", "Cristóbal", LocalDate.of(2019, 12, 12)),
                this.queries::findAll, this.queries::findById,
                this.adapter::toPagedModel, this.adapter::toModel,
                this.controller::findAll, this.controller::get);
    }

    @Override
    protected Writes writes() {
        return new Writes("/kids", this.commands::delete, this.controller::delete);
    }

    @Override
    protected ResponseEntity<KidModel> createAnswering(final KidView view) {
        final KidRequest request = new KidRequest("Alicia", "Cristóbal", LocalDate.of(2019, 12, 12));
        final CreateKidCommand command = new CreateKidCommand("Alicia", "Cristóbal", LocalDate.of(2019, 12, 12));
        when(this.adapter.toCommand(request)).thenReturn(command);
        when(this.commands.create(command)).thenReturn(view);
        return this.controller.create(request);
    }

    @Override
    protected Function<UUID, ResponseEntity<Void>> updateFinding(final UUID id, final UUID missing,
            final KidView view) {
        final KidPatchRequest request = new KidPatchRequest(null, "Ruiz", null, null, null);
        final UpdateKidCommand command = new UpdateKidCommand(null, "Ruiz", null, null, null);
        when(this.adapter.toCommand(request)).thenReturn(command);
        when(this.commands.update(id, command)).thenReturn(Optional.of(view));
        when(this.commands.update(missing, command)).thenReturn(Optional.empty());
        return target -> this.controller.update(target, request);
    }

}
