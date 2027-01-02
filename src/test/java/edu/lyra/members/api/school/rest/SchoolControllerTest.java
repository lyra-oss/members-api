package edu.lyra.members.api.school.rest;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

import edu.lyra.members.api.config.web.CrudControllerFixture;
import edu.lyra.members.api.school.application.SchoolCommand;
import edu.lyra.members.api.school.application.SchoolCommandService;
import edu.lyra.members.api.school.application.SchoolQueryService;
import edu.lyra.members.api.school.application.SchoolView;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.Mock;
import org.springframework.http.ResponseEntity;

import static org.mockito.Mockito.when;

class SchoolControllerTest
        extends CrudControllerFixture<SchoolView, SchoolModel> {

    @Mock
    private SchoolQueryService queries;

    @Mock
    private SchoolCommandService commands;

    @Mock
    private SchoolAdapter adapter;

    private SchoolController controller;

    @BeforeEach
    void setUp() {
        this.controller = new SchoolController(this.queries, this.commands, this.adapter);
    }

    @Override
    protected Reads<SchoolView, SchoolModel> reads() {
        return new Reads<>(
                () -> new SchoolView(UUID.randomUUID(), "Gloria Fuertes", null),
                SchoolView::id,
                () -> new SchoolModel(UUID.randomUUID(), "Gloria Fuertes"),
                this.queries::findAll, this.queries::findById,
                this.adapter::toPagedModel, this.adapter::toModel,
                this.controller::findAll, this.controller::get);
    }

    @Override
    protected Writes writes() {
        return new Writes("/schools", this.commands::delete, this.controller::delete);
    }

    @Override
    protected ResponseEntity<SchoolModel> createAnswering(final SchoolView view) {
        final SchoolRequest request = new SchoolRequest("Gloria Fuertes");
        final SchoolCommand command = new SchoolCommand("Gloria Fuertes");
        when(this.adapter.toCommand(request)).thenReturn(command);
        when(this.commands.create(command)).thenReturn(view);
        return this.controller.create(request);
    }

    @Override
    protected Function<UUID, ResponseEntity<Void>> updateFinding(final UUID id, final UUID missing,
            final SchoolView view) {
        final SchoolRequest request = new SchoolRequest("Gloria Fuertes");
        final SchoolCommand command = new SchoolCommand("Gloria Fuertes");
        when(this.adapter.toCommand(request)).thenReturn(command);
        when(this.commands.update(id, command)).thenReturn(Optional.of(view));
        when(this.commands.update(missing, command)).thenReturn(Optional.empty());
        return target -> this.controller.update(target, request);
    }

}
