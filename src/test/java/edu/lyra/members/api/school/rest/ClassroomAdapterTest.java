package edu.lyra.members.api.school.rest;

import java.util.List;
import java.util.UUID;

import edu.lyra.members.api.school.application.ClassroomView;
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

class ClassroomAdapterTest {

    @SuppressWarnings("unchecked")
    private final PagedResourcesAssembler<ClassroomView> pagedAssembler = mock(PagedResourcesAssembler.class);

    private final ClassroomAdapter adapter =
            new ClassroomAdapter(Mappers.getMapper(ClassroomRestMapper.class), this.pagedAssembler);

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
        final UUID           id    = UUID.randomUUID();
        final ClassroomModel model = this.adapter.toModel(new ClassroomView(id, 3, "A", null));
        assertEquals("A", model.getGroup());
        assertTrue(model.getRequiredLink("self").getHref().endsWith("/classrooms/" + id));
    }

    @Test
    void toPagedModelDelegatesToThePagedResourcesAssembler() {
        final PageImpl<ClassroomView>    page     = new PageImpl<>(List.of());
        final PagedModel<ClassroomModel> expected = PagedModel.empty();
        when(this.pagedAssembler.toModel(page, this.adapter)).thenReturn(expected);
        assertEquals(expected, this.adapter.toPagedModel(page));
    }

    @Test
    void toCommandCarriesTheClassroomRequest() {
        assertEquals("A", this.adapter.toCommand(new ClassroomRequest(3, "A", UUID.randomUUID(), null)).group());
    }

    @Test
    void toCommandCarriesTheClassroomPatchRequest() {
        assertEquals("B", this.adapter.toCommand(new ClassroomPatchRequest(4, "B")).group());
    }

    @Test
    void toModelLinksToTheTutorWhenThereIsOne() {
        final UUID           tutorId = UUID.randomUUID();
        final ClassroomModel model   =
                this.adapter.toModel(new ClassroomView(UUID.randomUUID(), 3, "A", tutorId));
        assertTrue(model.getRequiredLink("tutor").getHref().endsWith("/teachers/" + tutorId));
        assertRelationsAreDocumented(model);
    }

    @Test
    void toModelHasNoTutorLinkWithoutATutor() {
        final ClassroomModel model = this.adapter.toModel(new ClassroomView(UUID.randomUUID(), 3, "A", null));
        assertFalse(model.hasLink("tutor"));
    }

}
