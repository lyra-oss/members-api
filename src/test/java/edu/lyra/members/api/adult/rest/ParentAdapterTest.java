package edu.lyra.members.api.adult.rest;

import java.util.List;
import java.util.UUID;

import edu.lyra.members.api.adult.application.AdultView;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.PagedModel;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ParentAdapterTest {

    @SuppressWarnings("unchecked")
    private final PagedResourcesAssembler<AdultView> pagedAssembler = mock(PagedResourcesAssembler.class);

    private final ParentAdapter adapter =
            new ParentAdapter(Mappers.getMapper(AdultRestMapper.class), this.pagedAssembler);

    @BeforeEach
    void setUp() {
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest()));
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void toModelCopiesTheViewAndAddsASelfLink() {
        final UUID     id    = UUID.randomUUID();
        final ParentModel model = this.adapter.toModel(new AdultView(id, "Marta", "Ibáñez", "marta.ibanez@example.com"));
        assertEquals("Marta", model.getName());
        assertTrue(model.getRequiredLink("self").getHref().endsWith("/parents/" + id));
    }

    @Test
    void toPagedModelDelegatesToThePagedResourcesAssembler() {
        final PageImpl<AdultView>    page     = new PageImpl<>(List.of());
        final PagedModel<ParentModel> expected = PagedModel.empty();
        when(this.pagedAssembler.toModel(page, this.adapter)).thenReturn(expected);
        assertEquals(expected, this.adapter.toPagedModel(page));
    }

    @Test
    void toCommandCarriesTheParentRequest() {
        assertEquals("marta.ibanez@example.com", this.adapter.toCommand(new ParentRequest("Marta", "Ibáñez", "marta.ibanez@example.com")).mail());
    }

    @Test
    void toCommandCarriesTheParentPatchRequest() {
        assertEquals("Ruiz", this.adapter.toCommand(new ParentPatchRequest(null, "Ruiz", null)).surname());
    }

}
