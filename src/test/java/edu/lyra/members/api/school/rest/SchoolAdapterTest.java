package edu.lyra.members.api.school.rest;

import java.util.UUID;

import edu.lyra.members.api.config.web.RestAdapterFixture;
import edu.lyra.members.api.school.application.SchoolView;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.data.domain.Page;
import org.springframework.hateoas.PagedModel;

import static edu.lyra.members.api.config.web.LinkAssertions.assertRelationsAreDocumented;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SchoolAdapterTest
        extends RestAdapterFixture<SchoolView, SchoolModel> {

    private final SchoolAdapter adapter =
            new SchoolAdapter(Mappers.getMapper(SchoolRestMapper.class), this.pagedAssembler);

    @Override
    protected SchoolAdapter adapter() {
        return this.adapter;
    }

    @Override
    protected PagedModel<SchoolModel> toPagedModel(final Page<SchoolView> page) {
        return this.adapter.toPagedModel(page);
    }

    @Test
    void toModelCopiesTheViewAndAddsASelfLink() {
        final UUID        id    = UUID.randomUUID();
        final SchoolModel model = this.adapter.toModel(new SchoolView(id, "Gloria Fuertes", null));
        assertEquals("Gloria Fuertes", model.getName());
        assertTrue(model.getRequiredLink("self").getHref().endsWith("/schools/" + id));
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
