package edu.lyra.members.api.adult.rest;

import java.util.UUID;

import edu.lyra.members.api.adult.application.AdultView;
import edu.lyra.members.api.config.web.RestAdapterFixture;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.data.domain.Page;
import org.springframework.hateoas.PagedModel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParentAdapterTest
        extends RestAdapterFixture<AdultView, ParentModel> {

    private final ParentAdapter adapter =
            new ParentAdapter(Mappers.getMapper(AdultRestMapper.class), this.pagedAssembler);

    @Override
    protected ParentAdapter adapter() {
        return this.adapter;
    }

    @Override
    protected PagedModel<ParentModel> toPagedModel(final Page<AdultView> page) {
        return this.adapter.toPagedModel(page);
    }

    @Test
    void toModelCopiesTheViewAndAddsASelfLink() {
        final UUID     id    = UUID.randomUUID();
        final ParentModel model = this.adapter.toModel(new AdultView(id, "Marta", "Ibáñez", "marta.ibanez@example.com"));
        assertEquals("Marta", model.getName());
        assertTrue(model.getRequiredLink("self").getHref().endsWith("/parents/" + id));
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
