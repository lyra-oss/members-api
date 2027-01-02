package edu.lyra.members.api.config.web;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.PagedModel;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** A REST adapter with the request that its links are built from. */
public abstract class RestAdapterFixture<V, M extends RepresentationModel<? extends M>> {

    @SuppressWarnings("unchecked")
    protected final PagedResourcesAssembler<V> pagedAssembler = mock(PagedResourcesAssembler.class);

    @BeforeEach
    void bindRequest() {
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest()));
    }

    @AfterEach
    void unbindRequest() {
        RequestContextHolder.resetRequestAttributes();
    }

    protected abstract RepresentationModelAssembler<V, M> adapter();

    protected abstract PagedModel<M> toPagedModel(Page<V> page);

    @Test
    void toPagedModelDelegatesToThePagedResourcesAssembler() {
        final PageImpl<V>   page     = new PageImpl<>(List.of());
        final PagedModel<M> expected = PagedModel.empty();
        when(this.pagedAssembler.toModel(page, adapter())).thenReturn(expected);
        assertEquals(expected, toPagedModel(page));
    }

}
