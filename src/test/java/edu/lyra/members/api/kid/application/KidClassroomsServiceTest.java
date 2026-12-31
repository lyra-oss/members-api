package edu.lyra.members.api.kid.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.kid.domain.Kid;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class KidClassroomsServiceTest
        extends KidServiceFixture {

    @Test
    void findByClassroomReturnsEmptyWhenTheSchoolHasNoSuchClassroom() {
        final UUID schoolId    = UUID.randomUUID();
        final UUID classroomId = UUID.randomUUID();
        when(this.classroomDirectory.belongsTo(classroomId, schoolId)).thenReturn(false);
        assertEquals(Optional.empty(),
                     this.associationsQueries.findByClassroom(schoolId, classroomId, PageRequest.of(0, 20)));
        verifyNoInteractions(this.associationsPolicy);
    }

    @Test
    void findByClassroomAuthorizesBeforeListing() {
        final UUID     schoolId    = UUID.randomUUID();
        final UUID     classroomId = UUID.randomUUID();
        final Pageable pageable    = PageRequest.of(0, 20);
        when(this.classroomDirectory.belongsTo(classroomId, schoolId)).thenReturn(true);
        when(this.views.findByClassroomId(classroomId, Kid.ORDER.of(pageable)))
                .thenReturn(new PageImpl<>(List.of(this.mapper.toView(aKid()))));
        assertEquals("Alicia", this.associationsQueries.findByClassroom(schoolId, classroomId, pageable).orElseThrow()
                                           .getContent().getFirst().name());
        verify(this.associationsPolicy).authorizeClassroomListing(classroomId);
    }

    @Test
    void enrollReturnsFalseWhenTheKidOrTheClassroomIsMissing() {
        final UUID classroomId = UUID.randomUUID();
        final Kid  kid         = aKid();
        when(this.kidRepository.findById(kid.getId())).thenReturn(Optional.empty()).thenReturn(Optional.of(kid));
        when(this.classroomDirectory.lockIfExists(classroomId)).thenReturn(false);
        assertFalse(this.associationsCommands.enroll(classroomId, kid.getId()));
        assertFalse(this.associationsCommands.enroll(classroomId, kid.getId()));
        verify(this.kidRepository, never()).save(any());
    }

    @Test
    void enrollAuthorizesBeforeSaving() {
        final UUID classroomId = UUID.randomUUID();
        final Kid  kid         = aKid();
        when(this.kidRepository.findById(kid.getId())).thenReturn(Optional.of(kid));
        when(this.classroomDirectory.lockIfExists(classroomId)).thenReturn(true);
        assertTrue(this.associationsCommands.enroll(classroomId, kid.getId()));
        verify(this.associationsPolicy).authorizeEnrolment(kid, classroomId);
        verify(this.kidRepository).save(kid);
        assertEquals(classroomId, kid.getClassroomId());
    }

    @Test
    void unenrollReturnsFalseWhenTheKidIsNotInThatClassroom() {
        final Kid kid = aKid();
        kid.setClassroomId(UUID.randomUUID());
        when(this.kidRepository.findById(kid.getId())).thenReturn(Optional.of(kid));
        assertFalse(this.associationsCommands.unenroll(UUID.randomUUID(), kid.getId()));
        verify(this.kidRepository, never()).save(any());
    }

    @Test
    void unenrollAuthorizesBeforeTakingTheKidOut() {
        final UUID classroomId = UUID.randomUUID();
        final Kid  kid         = aKid();
        kid.setClassroomId(classroomId);
        when(this.kidRepository.findById(kid.getId())).thenReturn(Optional.of(kid));
        assertTrue(this.associationsCommands.unenroll(classroomId, kid.getId()));
        verify(this.associationsPolicy).authorizeUnenrolment(classroomId);
        verify(this.kidRepository).save(kid);
        assertNull(kid.getClassroomId());
    }

}
