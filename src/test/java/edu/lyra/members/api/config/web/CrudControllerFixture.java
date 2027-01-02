package edu.lyra.members.api.config.web;

import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;

import org.junit.jupiter.api.Test;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static edu.lyra.members.api.ApiRoot.API_PATH;
import static edu.lyra.members.api.config.web.ResponseAssertions.assertNoContentThenNotFound;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/** What every controller of a resource that is created, updated and deleted does. */
public abstract class CrudControllerFixture<V, M extends RepresentationModel<? extends M>>
        extends ReadControllerFixture<V, M> {

    /** The collection's path under the version, such as "/schools", and the two calls that delete. */
    public record Writes(String collection, Predicate<UUID> commandDelete,
                         Function<UUID, ResponseEntity<Void>> delete) {}

    protected abstract Writes writes();

    // Has the adapter and the commands create this view from a request, and sends that request.
    protected abstract ResponseEntity<M> createAnswering(V view);

    // Has the commands update id, answering with this view, and find no missing one. Returns the endpoint.
    protected abstract Function<UUID, ResponseEntity<Void>> updateFinding(UUID id, UUID missing, V view);

    @Test
    void createReturnsCreatedWithTheSelfLinkAsLocation() {
        final V      view  = reads().aView().get();
        final M      model = reads().aModel().get();
        final String path  = API_PATH + writes().collection() + "/" + reads().idOf().apply(view);
        model.add(Link.of("http://localhost" + path).withSelfRel());
        when(reads().toModel().apply(view)).thenReturn(model);
        final ResponseEntity<M> response = createAnswering(view);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertTrue(String.valueOf(response.getHeaders().getLocation()).endsWith(path));
        assertEquals(model, response.getBody());
    }

    @Test
    void updateReturnsNoContentWhenFoundAndNotFoundOtherwise() {
        final UUID                                 id       = UUID.randomUUID();
        final UUID                                 missing  = UUID.randomUUID();
        final Function<UUID, ResponseEntity<Void>> endpoint = updateFinding(id, missing, reads().aView().get());
        assertEquals(HttpStatus.NO_CONTENT, endpoint.apply(id).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, endpoint.apply(missing).getStatusCode());
    }

    @Test
    void deleteReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id = UUID.randomUUID();
        when(writes().commandDelete().test(id)).thenReturn(true, false);
        assertNoContentThenNotFound(() -> writes().delete().apply(id));
    }

}
