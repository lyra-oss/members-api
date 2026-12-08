package edu.lyra.members.api.school.rest;

import java.util.List;
import java.util.UUID;

import edu.lyra.members.api.person.PersonSummary;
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

class TeacherSummaryAdapterTest {

    @SuppressWarnings("unchecked")
    private final PagedResourcesAssembler<PersonSummary> pagedAssembler = mock(PagedResourcesAssembler.class);

    private final TeacherSummaryAdapter adapter =
            new TeacherSummaryAdapter(Mappers.getMapper(SchoolRestMapper.class), this.pagedAssembler);

    @BeforeEach
    void setUp() {
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest()));
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void toModelCopiesTheSummaryAndLinksToTheTeacher() {
        final UUID                id    = UUID.randomUUID();
        final TeacherSummaryModel model =
                this.adapter.toModel(new PersonSummary(id, "Marta", "Ibáñez", "marta.ibanez@example.com"));
        assertEquals("Marta", model.getName());
        assertEquals("Ibáñez", model.getSurname());
        assertTrue(model.getRequiredLink("self").getHref().endsWith("/teachers/" + id));
    }

    @Test
    void toPagedModelDelegatesToThePagedResourcesAssembler() {
        final PageImpl<PersonSummary>         page     = new PageImpl<>(List.of());
        final PagedModel<TeacherSummaryModel> expected = PagedModel.empty();
        when(this.pagedAssembler.toModel(page, this.adapter)).thenReturn(expected);
        assertEquals(expected, this.adapter.toPagedModel(page));
    }

}
