package edu.lyra.members.api.school.rest;

import java.util.List;
import java.util.UUID;

import edu.lyra.members.api.school.application.SchoolView;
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

import static edu.lyra.members.api.config.web.LinkAssertions.assertRelationsAreDocumented;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SchoolAdapterTest {

    @SuppressWarnings("unchecked")
    private final PagedResourcesAssembler<SchoolView> pagedAssembler = mock(PagedResourcesAssembler.class);

    private final SchoolAdapter adapter =
            new SchoolAdapter(Mappers.getMapper(SchoolRestMapper.class), this.pagedAssembler);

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
        final UUID        id    = UUID.randomUUID();
        final SchoolModel model = this.adapter.toModel(new SchoolView(id, "Gloria Fuertes", null));
        assertEquals("Gloria Fuertes", model.getName());
        assertTrue(model.getRequiredLink("self").getHref().endsWith("/schools/" + id));
    }

    @Test
    void toPagedModelDelegatesToThePagedResourcesAssembler() {
        final PageImpl<SchoolView>    page     = new PageImpl<>(List.of());
        final PagedModel<SchoolModel> expected = PagedModel.empty();
        when(this.pagedAssembler.toModel(page, this.adapter)).thenReturn(expected);
        assertEquals(expected, this.adapter.toPagedModel(page));
    }

    @Test
    void toCommandCarriesTheSchoolRequest() {
        assertEquals("Gloria Fuertes", this.adapter.toCommand(new SchoolRequest("Gloria Fuertes")).name());
    }

    @Test
    void toModelLinksToTheDirectorOnlyWhenThereIsOne() {
        final UUID        directorId = UUID.randomUUID();
        final SchoolModel directed   =
                this.adapter.toModel(new SchoolView(UUID.randomUUID(), "Gloria Fuertes", directorId));
        assertTrue(directed.getRequiredLink("director").getHref().endsWith("/teachers/" + directorId));
        assertRelationsAreDocumented(directed);
        final SchoolModel undirected =
                this.adapter.toModel(new SchoolView(UUID.randomUUID(), "Gloria Fuertes", null));
        assertFalse(undirected.hasLink("director"));
    }

}
