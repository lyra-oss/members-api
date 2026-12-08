package edu.lyra.members.api.person.application;

import java.util.UUID;

import edu.lyra.members.api.person.domain.Person;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

class PersonMapperTest {

    private final PersonMapper mapper = Mappers.getMapper(PersonMapper.class);

    @Test
    void toEntityMapsNameSurnameAndMailAndLeavesTheIdAndRolesUnset() {
        final Person person =
                this.mapper.toEntity(new RegisterPersonCommand("Esteban", "Cristóbal", "esteban.cristobal@example.com"));
        assertEquals("Esteban", person.getName());
        assertEquals("Cristóbal", person.getSurname());
        assertEquals("esteban.cristobal@example.com", person.getMail());
        assertNull(person.getId());
        assertFalse(person.isParent());
        assertFalse(person.isTeacher());
    }

    @Test
    void toViewMapsIdNameSurnameAndMail() {
        final Person person = new Person();
        person.setName("Esteban");
        person.setSurname("Cristóbal");
        person.setMail("esteban.cristobal@example.com");
        ReflectionTestUtils.setField(person, "id", UUID.randomUUID());
        final PersonView view = this.mapper.toView(person);
        assertEquals(person.getId(), view.id());
        assertEquals("Esteban", view.name());
        assertEquals("Cristóbal", view.surname());
        assertEquals("esteban.cristobal@example.com", view.mail());
    }

    @Test
    void updateAppliesOnlyTheProvidedFields() {
        final Person person = new Person();
        person.setName("Esteban");
        person.setSurname("Cristóbal");
        person.setMail("esteban.cristobal@example.com");
        this.mapper.update(new UpdatePersonCommand(null, "Cristóbal Ruiz", null), person);
        assertEquals("Esteban", person.getName());
        assertEquals("Cristóbal Ruiz", person.getSurname());
        assertEquals("esteban.cristobal@example.com", person.getMail());
    }

}
