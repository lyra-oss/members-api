package edu.lyra.members.api.adult.application;

import java.util.UUID;

import edu.lyra.members.api.adult.domain.Adult;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

class AdultMapperTest {

    private final AdultMapper mapper = Mappers.getMapper(AdultMapper.class);

    @Test
    void toEntityMapsNameSurnameAndMailAndLeavesTheIdAndRolesUnset() {
        final Adult adult =
                this.mapper.toEntity(new RegisterAdultCommand("Esteban", "Cristóbal", "esteban.cristobal@example.com"));
        assertEquals("Esteban", adult.getName());
        assertEquals("Cristóbal", adult.getSurname());
        assertEquals("esteban.cristobal@example.com", adult.getMail());
        assertNull(adult.getId());
        assertFalse(adult.isParent());
        assertFalse(adult.isTeacher());
    }

    @Test
    void toViewMapsIdNameSurnameAndMail() {
        final Adult adult = new Adult();
        adult.setName("Esteban");
        adult.setSurname("Cristóbal");
        adult.setMail("esteban.cristobal@example.com");
        ReflectionTestUtils.setField(adult, "id", UUID.randomUUID());
        final AdultView view = this.mapper.toView(adult);
        assertEquals(adult.getId(), view.id());
        assertEquals("Esteban", view.name());
        assertEquals("Cristóbal", view.surname());
        assertEquals("esteban.cristobal@example.com", view.mail());
    }

    @Test
    void updateAppliesOnlyTheProvidedFields() {
        final Adult adult = new Adult();
        adult.setName("Esteban");
        adult.setSurname("Cristóbal");
        adult.setMail("esteban.cristobal@example.com");
        this.mapper.update(new UpdateAdultCommand(null, "Cristóbal Ruiz", null), adult);
        assertEquals("Esteban", adult.getName());
        assertEquals("Cristóbal Ruiz", adult.getSurname());
        assertEquals("esteban.cristobal@example.com", adult.getMail());
    }

}
