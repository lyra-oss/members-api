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

class TeacherAdapterTest {

    @SuppressWarnings("unchecked")
    private final PagedResourcesAssembler<AdultView> pagedAssembler = mock(PagedResourcesAssembler.class);

    private final TeacherAdapter adapter =
            new TeacherAdapter(Mappers.getMapper(AdultRestMapper.class), this.pagedAssembler);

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
        final TeacherModel model = this.adapter.toModel(new AdultView(id, "Marta", "Ibáñez", "marta.ibanez@example.com"));
        assertEquals("Marta", model.getName());
        assertTrue(model.getRequiredLink("self").getHref().endsWith("/teachers/" + id));
    }

    @Test
    void toPagedModelDelegatesToThePagedResourcesAssembler() {
        final PageImpl<AdultView>     page     = new PageImpl<>(List.of());
        final PagedModel<TeacherModel> expected = PagedModel.empty();
        when(this.pagedAssembler.toModel(page, this.adapter)).thenReturn(expected);
        assertEquals(expected, this.adapter.toPagedModel(page));
    }

    @Test
    void toCommandCarriesTheTeacherRequest() {
        assertEquals("marta.ibanez@example.com", this.adapter.toCommand(new TeacherRequest("Marta", "Ibáñez", "marta.ibanez@example.com")).mail());
    }

    @Test
    void toCommandCarriesTheTeacherPatchRequest() {
        assertEquals("Ruiz", this.adapter.toCommand(new TeacherPatchRequest(null, "Ruiz", null)).surname());
    }

}
