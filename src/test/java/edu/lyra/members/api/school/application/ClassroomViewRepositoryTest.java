package edu.lyra.members.api.school.application;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** How a page of classrooms is put together from the list and the count that the database answers. */
class ClassroomViewRepositoryTest {

    private static final Pageable ONE_PER_PAGE = PageRequest.of(0, 1);

    private final ClassroomViewRepository views = mock(ClassroomViewRepository.class, CALLS_REAL_METHODS);

    private final ClassroomView classroom = new ClassroomView(UUID.randomUUID(), 1, "A", null);

    @Test
    void aPageOfEveryClassroomCarriesHowManyThereAre() {
        when(this.views.findViewsBy(ONE_PER_PAGE)).thenReturn(List.of(this.classroom));
        when(this.views.countViewsBy()).thenReturn(3L);

        final Page<ClassroomView> page = this.views.findViews(ONE_PER_PAGE);

        assertEquals(List.of(this.classroom), page.getContent());
        assertEquals(3, page.getTotalElements());
    }

    @Test
    void aPageOfASchoolsClassroomsCarriesHowManyItHas() {
        final UUID school = UUID.randomUUID();
        when(this.views.findViewsBySchoolId(school, ONE_PER_PAGE)).thenReturn(List.of(this.classroom));
        when(this.views.countViewsBySchoolId(school)).thenReturn(2L);

        final Page<ClassroomView> page = this.views.findViewsOfSchool(school, ONE_PER_PAGE);

        assertEquals(List.of(this.classroom), page.getContent());
        assertEquals(2, page.getTotalElements());
    }

}
