package edu.lyra.members.api.kid.rest;

import java.time.LocalDate;
import java.util.UUID;

import edu.lyra.members.api.config.web.RestAdapterFixture;
import edu.lyra.members.api.kid.application.KidView;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.data.domain.Page;
import org.springframework.hateoas.PagedModel;

import static edu.lyra.members.api.config.web.LinkAssertions.assertRelationsAreDocumented;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KidAdapterTest
        extends RestAdapterFixture<KidView, KidModel> {

    private final KidAdapter adapter =
            new KidAdapter(Mappers.getMapper(KidRestMapper.class), this.pagedAssembler);

    @Override
    protected KidAdapter adapter() {
        return this.adapter;
    }

    @Override
    protected PagedModel<KidModel> toPagedModel(final Page<KidView> page) {
        return this.adapter.toPagedModel(page);
    }

    @Test
    void toModelCopiesTheViewAndAddsASelfLink() {
        final UUID     id    = UUID.randomUUID();
        final KidModel model = this.adapter.toModel(
                new KidView(id, "Alicia", "Cristóbal", LocalDate.of(2019, 12, 12), UUID.randomUUID(), null));
        assertEquals("Alicia", model.getName());
        assertTrue(model.getRequiredLink("self").getHref().endsWith("/kids/" + id));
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
    void toModelOmitsTheLinkOfAClassroomThatTheKidDoesNotHave() {
        assertFalse(this.adapter.toModel(aKid(UUID.randomUUID(), null)).hasLink("classroom"));
    }

}
