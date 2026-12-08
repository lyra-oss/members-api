package edu.lyra.members.api.classroom.application;

import java.util.UUID;

import edu.lyra.members.api.classroom.domain.Classroom;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ClassroomMapperTest {

    private final ClassroomMapper mapper = Mappers.getMapper(ClassroomMapper.class);

    @Test
    void toEntityMapsCourseAndGroupAndLeavesTheRestToTheService() {
        final Classroom classroom =
                this.mapper.toEntity(new CreateClassroomCommand(3, "A", UUID.randomUUID(), UUID.randomUUID()));
        assertEquals(3, classroom.getCourse());
        assertEquals("A", classroom.getGroup());
        assertNull(classroom.getSchool());
        assertNull(classroom.getTutorId());
        assertNull(classroom.getId());
    }

    @Test
    void toViewMapsIdCourseAndGroup() {
        final Classroom classroom = new Classroom();
        classroom.setCourse(3);
        classroom.setGroup("A");
        ReflectionTestUtils.setField(classroom, "id", UUID.randomUUID());
        final ClassroomView view = this.mapper.toView(classroom);
        assertEquals(classroom.getId(), view.id());
        assertEquals(3, view.course());
        assertEquals("A", view.group());
    }

    @Test
    void updateAppliesOnlyTheProvidedFields() {
        final Classroom classroom = new Classroom();
        classroom.setCourse(3);
        classroom.setGroup("A");
        this.mapper.update(new UpdateClassroomCommand(4, null), classroom);
        assertEquals(4, classroom.getCourse());
        assertEquals("A", classroom.getGroup());
    }

}
