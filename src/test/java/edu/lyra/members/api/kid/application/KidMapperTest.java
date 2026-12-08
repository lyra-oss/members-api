package edu.lyra.members.api.kid.application;

import java.time.LocalDate;
import java.util.UUID;

import edu.lyra.members.api.classroom.domain.Classroom;
import edu.lyra.members.api.kid.domain.Kid;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class KidMapperTest {

    private final KidMapper mapper = Mappers.getMapper(KidMapper.class);

    @Test
    void toEntityMapsNameSurnameAndBirthdateAndLeavesTheIdParentAndClassroomUnset() {
        final Kid kid = this.mapper.toEntity(new CreateKidCommand("Alicia", "Cristóbal", LocalDate.of(2019, 12, 12)));
        assertEquals("Alicia", kid.getName());
        assertEquals("Cristóbal", kid.getSurname());
        assertEquals(LocalDate.of(2019, 12, 12), kid.getBirthdate());
        assertNull(kid.getId());
        assertNull(kid.getParentId());
        assertNull(kid.getClassroom());
    }

    @Test
    void toViewMapsIdNameSurnameAndBirthdate() {
        final Kid kid = new Kid();
        kid.setName("Alicia");
        kid.setSurname("Cristóbal");
        kid.setBirthdate(LocalDate.of(2019, 12, 12));
        ReflectionTestUtils.setField(kid, "id", UUID.randomUUID());
        final KidView view = this.mapper.toView(kid);
        assertEquals(kid.getId(), view.id());
        assertEquals("Alicia", view.name());
        assertEquals("Cristóbal", view.surname());
        assertEquals(LocalDate.of(2019, 12, 12), view.birthdate());
    }

    @Test
    void updateAppliesOnlyTheProvidedFields() {
        final Kid    kid    = new Kid();
        final UUID parent = aParent();
        kid.setName("Alicia");
        kid.setSurname("Cristóbal");
        kid.setBirthdate(LocalDate.of(2019, 12, 12));
        kid.setParentId(parent);
        this.mapper.update(new UpdateKidCommand(null, "Cristóbal Ruiz", null, null, null), kid);
        assertEquals("Alicia", kid.getName());
        assertEquals("Cristóbal Ruiz", kid.getSurname());
        assertEquals(LocalDate.of(2019, 12, 12), kid.getBirthdate());
    }

    private static UUID aParent() {
        return UUID.randomUUID();
    }

    @Test
    void updateNeverTouchesTheParentOrTheClassroom() {
        final Kid       kid       = new Kid();
        final UUID      parent    = aParent();
        final Classroom classroom = aClassroom();
        kid.setParentId(parent);
        kid.setClassroom(classroom);
        this.mapper.update(new UpdateKidCommand(null, null, null, aParent(), UUID.randomUUID()), kid);
        assertEquals(parent, kid.getParentId());
        assertEquals(classroom, kid.getClassroom());
    }

    private static Classroom aClassroom() {
        final Classroom classroom = new Classroom();
        ReflectionTestUtils.setField(classroom, "id", UUID.randomUUID());
        return classroom;
    }

}
