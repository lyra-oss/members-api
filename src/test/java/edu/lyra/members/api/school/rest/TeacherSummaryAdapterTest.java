package edu.lyra.members.api.school.rest;

import java.util.UUID;

import edu.lyra.members.api.adult.AdultSummary;
import edu.lyra.members.api.config.web.RestAdapterFixture;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.data.domain.Page;
import org.springframework.hateoas.PagedModel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TeacherSummaryAdapterTest
        extends RestAdapterFixture<AdultSummary, TeacherSummaryModel> {

    private final TeacherSummaryAdapter adapter =
            new TeacherSummaryAdapter(Mappers.getMapper(SchoolRestMapper.class), this.pagedAssembler);

    @Override
    protected TeacherSummaryAdapter adapter() {
        return this.adapter;
    }

    @Override
    protected PagedModel<TeacherSummaryModel> toPagedModel(final Page<AdultSummary> page) {
        return this.adapter.toPagedModel(page);
    }

    @Test
    void toModelCopiesTheSummaryAndLinksToTheTeacher() {
        final UUID                id    = UUID.randomUUID();
        final TeacherSummaryModel model =
                this.adapter.toModel(new AdultSummary(id, "Marta", "Ibáñez", "marta.ibanez@example.com"));
        assertEquals("Marta", model.getName());
        assertEquals("Ibáñez", model.getSurname());
        assertTrue(model.getRequiredLink("self").getHref().endsWith("/teachers/" + id));
    }

}
