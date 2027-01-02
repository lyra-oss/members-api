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

class TeacherAdapterTest
        extends RestAdapterFixture<AdultView, TeacherModel> {

    private final TeacherAdapter adapter =
            new TeacherAdapter(Mappers.getMapper(AdultRestMapper.class), this.pagedAssembler);

    @Override
    protected TeacherAdapter adapter() {
        return this.adapter;
    }

    @Override
    protected PagedModel<TeacherModel> toPagedModel(final Page<AdultView> page) {
        return this.adapter.toPagedModel(page);
    }

    @Test
    void toModelCopiesTheViewAndAddsASelfLink() {
        final UUID     id    = UUID.randomUUID();
        final TeacherModel model = this.adapter.toModel(new AdultView(id, "Marta", "Ibáñez", "marta.ibanez@example.com"));
        assertEquals("Marta", model.getName());
        assertTrue(model.getRequiredLink("self").getHref().endsWith("/teachers/" + id));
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
