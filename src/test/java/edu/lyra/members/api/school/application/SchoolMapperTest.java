package edu.lyra.members.api.school.application;

import java.util.UUID;

import edu.lyra.members.api.school.domain.School;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SchoolMapperTest {

    private final SchoolMapper mapper = Mappers.getMapper(SchoolMapper.class);

    @Test
    void toEntityMapsTheNameAndLeavesTheIdUnset() {
        final School school = this.mapper.toEntity(new SchoolCommand("Gloria Fuertes"));
        assertEquals("Gloria Fuertes", school.getName());
        assertNull(school.getId());
    }

    @Test
    void toViewMapsIdAndName() {
        final School school = new School();
        school.setName("Gloria Fuertes");
        ReflectionTestUtils.setField(school, "id", UUID.randomUUID());
        final SchoolView view = this.mapper.toView(school);
        assertEquals(school.getId(), view.id());
        assertEquals("Gloria Fuertes", view.name());
    }

    @Test
    void updateAppliesTheProvidedNameOntoTheExistingEntity() {
        final School school = new School();
        school.setName("Old name");
        this.mapper.update(new SchoolCommand("New name"), school);
        assertEquals("New name", school.getName());
    }

}
