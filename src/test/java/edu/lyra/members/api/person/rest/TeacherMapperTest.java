package edu.lyra.members.api.person.rest;

import java.util.UUID;

import edu.lyra.members.api.person.domain.Person;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

class TeacherMapperTest {

    private final TeacherMapper mapper = Mappers.getMapper(TeacherMapper.class);

    @Test
    void toEntityMapsNameSurnameAndMailAndLeavesTheIdAndRolesUnset() {
        final Person teacher =
                this.mapper.toEntity(new TeacherRequest("Marta", "Ibáñez", "marta.ibanez@example.com"));
        assertEquals("Marta", teacher.getName());
        assertEquals("Ibáñez", teacher.getSurname());
        assertEquals("marta.ibanez@example.com", teacher.getMail());
        assertNull(teacher.getId());
        assertFalse(teacher.isTeacher());
    }

    @Test
    void toModelMapsIdNameSurnameAndMail() {
        final Person teacher = new Person();
        teacher.setName("Marta");
        teacher.setSurname("Ibáñez");
        teacher.setMail("marta.ibanez@example.com");
        ReflectionTestUtils.setField(teacher, "id", UUID.randomUUID());
        final TeacherModel model = this.mapper.toModel(teacher);
        assertEquals(teacher.getId(), model.getId());
        assertEquals("Marta", model.getName());
        assertEquals("Ibáñez", model.getSurname());
        assertEquals("marta.ibanez@example.com", model.getMail());
    }

    @Test
    void updateAppliesOnlyTheProvidedFields() {
        final Person teacher = new Person();
        teacher.setName("Marta");
        teacher.setSurname("Ibáñez");
        teacher.setMail("marta.ibanez@example.com");
        this.mapper.update(new TeacherPatchRequest(null, "Ibáñez Ruiz", null), teacher);
        assertEquals("Marta", teacher.getName());
        assertEquals("Ibáñez Ruiz", teacher.getSurname());
        assertEquals("marta.ibanez@example.com", teacher.getMail());
    }

}
