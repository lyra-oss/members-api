package edu.lyra.members.api.config.web;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.hateoas.PagedModel;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

/** What every controller of a resource does with its reads. */
@ExtendWith(MockitoExtension.class)
public abstract class ReadControllerFixture<V, M extends RepresentationModel<? extends M>> {

    /** A view and a model of the resource, the calls of the mocks, which the tests stub, and the endpoints. */
    public record Reads<V, M>(
            Supplier<V> aView, Function<V, UUID> idOf, Supplier<M> aModel,
            Function<Pageable, Page<V>> queryAll, Function<UUID, Optional<V>> queryOne,
            Function<Page<V>, PagedModel<M>> toPagedModel, Function<V, M> toModel,
            Function<Pageable, PagedModel<M>> findAll, Function<UUID, ResponseEntity<M>> get) {}

    protected abstract Reads<V, M> reads();

    @Test
    void findAllReturnsThePagedModels() {
        final Pageable      pageable = Pageable.unpaged();
        final Page<V>       page     = Page.empty();
        final PagedModel<M> expected = PagedModel.empty();
        when(reads().queryAll().apply(pageable)).thenReturn(page);
        when(reads().toPagedModel().apply(page)).thenReturn(expected);
        assertEquals(expected, reads().findAll().apply(pageable));
    }

    @Test
    void getReturnsTheModelWhenFound() {
        final V    view  = reads().aView().get();
        final M    model = reads().aModel().get();
        final UUID id    = reads().idOf().apply(view);
        when(reads().queryOne().apply(id)).thenReturn(Optional.of(view));
        when(reads().toModel().apply(view)).thenReturn(model);
        assertEquals(model, reads().get().apply(id).getBody());
    }

    @Test
    void getReturnsNotFoundWhenMissing() {
        final UUID id = UUID.randomUUID();
        when(reads().queryOne().apply(id)).thenReturn(Optional.empty());
        assertEquals(HttpStatus.NOT_FOUND, reads().get().apply(id).getStatusCode());
    }

}
