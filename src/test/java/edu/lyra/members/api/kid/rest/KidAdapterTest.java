package edu.lyra.members.api.kid.rest;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import edu.lyra.members.api.kid.application.KidView;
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

class KidAdapterTest {

    @SuppressWarnings("unchecked")
    private final PagedResourcesAssembler<KidView> pagedAssembler = mock(PagedResourcesAssembler.class);

    private final KidAdapter adapter =
            new KidAdapter(Mappers.getMapper(KidRestMapper.class), this.pagedAssembler);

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
        final KidModel model = this.adapter.toModel(new KidView(id, "Alicia", "Cristóbal", LocalDate.of(2019, 12, 12), null, null));
        assertEquals("Alicia", model.getName());
        assertTrue(model.getRequiredLink("self").getHref().endsWith("/kids/" + id));
    }

    @Test
    void toPagedModelDelegatesToThePagedResourcesAssembler() {
        final PageImpl<KidView>    page     = new PageImpl<>(List.of());
        final PagedModel<KidModel> expected = PagedModel.empty();
        when(this.pagedAssembler.toModel(page, this.adapter)).thenReturn(expected);
        assertEquals(expected, this.adapter.toPagedModel(page));
    }

    @Test
    void toCommandCarriesTheKidRequest() {
        assertEquals("Alicia", this.adapter.toCommand(new KidRequest("Alicia", "Cristóbal", LocalDate.of(2019, 12, 12))).name());
    }

    @Test
    void toCommandCarriesTheKidPatchRequest() {
        assertEquals("Ruiz", this.adapter.toCommand(new KidPatchRequest(null, "Ruiz", null, null, null)).surname());
    }

    @Test
    void toModelLinksToTheParentAndTheClassroom() {
        final UUID     parentId    = UUID.randomUUID();
        final UUID     classroomId = UUID.randomUUID();
        final KidModel model       = this.adapter.toModel(aKid(parentId, classroomId));
        assertTrue(model.getRequiredLink("parent").getHref().endsWith("/parents/" + parentId));
        assertTrue(model.getRequiredLink("classroom").getHref().endsWith("/classrooms/" + classroomId));
        assertRelationsAreDocumented(model);
    }

    private static KidView aKid(final UUID parentId, final UUID classroomId) {
        return new KidView(UUID.randomUUID(), "Alicia", "Cristóbal", LocalDate.of(2019, 12, 12), parentId,
                           classroomId);
    }

    @Test
    void toModelOmitsTheLinksOfWhatTheKidDoesNotHave() {
        final KidModel model = this.adapter.toModel(aKid(null, null));
        assertFalse(model.hasLink("parent"));
        assertFalse(model.hasLink("classroom"));
    }

}
