package edu.lyra.members.api.school.rest;

import java.util.UUID;

import edu.lyra.members.api.config.web.RestAdapterFixture;
import edu.lyra.members.api.school.application.ClassroomView;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.data.domain.Page;
import org.springframework.hateoas.PagedModel;

import static edu.lyra.members.api.config.web.LinkAssertions.assertRelationsAreDocumented;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClassroomAdapterTest
        extends RestAdapterFixture<ClassroomView, ClassroomModel> {

    private final ClassroomAdapter adapter =
            new ClassroomAdapter(Mappers.getMapper(ClassroomRestMapper.class), this.pagedAssembler);

    @Override
    protected ClassroomAdapter adapter() {
        return this.adapter;
    }

    @Override
    protected PagedModel<ClassroomModel> toPagedModel(final Page<ClassroomView> page) {
        return this.adapter.toPagedModel(page);
    }

    @Test
    void toModelCopiesTheViewAndAddsASelfLink() {
        final UUID           id    = UUID.randomUUID();
        final ClassroomModel model = this.adapter.toModel(new ClassroomView(id, 3, "A", null));
        assertEquals("A", model.getGroup());
        assertTrue(model.getRequiredLink("self").getHref().endsWith("/classrooms/" + id));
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
