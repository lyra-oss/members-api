package edu.lyra.members.api.school.application;

import java.util.Set;
import java.util.UUID;

import edu.lyra.members.api.adult.Role;
import edu.lyra.members.api.school.domain.ClassroomRepository;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import edu.lyra.members.api.school.exceptions.TeacherAssignedToClassroomException;
import edu.lyra.members.api.school.exceptions.TeacherAssignedToSchoolException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TeacherRoleGuardTest {

    @Mock
    private ClassroomRepository   classroomRepository;
    @Mock
    private StaffMemberRepository staffMemberRepository;

    private TeacherRoleGuard guard;

    @BeforeEach
    void setUp() {
        this.guard = new TeacherRoleGuard(this.classroomRepository, this.staffMemberRepository);
    }

    @Test
    void guardsTheTeacherRole() {
        assertEquals(Role.TEACHER, this.guard.role());
    }

    @Test
    void allowsRemovingATeacherNothingDependsOn() {
        assertDoesNotThrow(() -> this.guard.verifyRevocable(UUID.randomUUID()));
    }

    @Test
    void refusesWhileTheTeacherStillHasAClassroomAndReportsThatFirst() {
        final UUID id = UUID.randomUUID();
        when(this.classroomRepository.findIdsTaughtOrTutoredBy(id)).thenReturn(Set.of(UUID.randomUUID()));
        assertThrows(TeacherAssignedToClassroomException.class, () -> this.guard.verifyRevocable(id));
        verifyNoInteractions(this.staffMemberRepository);
    }

    @Test
    void refusesWhileTheTeacherStillWorksAtASchool() {
        final UUID id = UUID.randomUUID();
        when(this.staffMemberRepository.existsById(id)).thenReturn(true);
        assertThrows(TeacherAssignedToSchoolException.class, () -> this.guard.verifyRevocable(id));
    }

}
