package edu.lyra.members.api.person.application;

import java.util.List;
import java.util.UUID;

import edu.lyra.members.api.person.Role;
import edu.lyra.members.api.person.RoleRevocationGuard;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoleRevocationTest {

    @Mock
    private RoleRevocationGuard parentGuard;
    @Mock
    private RoleRevocationGuard teacherGuard;

    @Test
    void asksOnlyTheGuardsOfTheRoleBeingRemoved() {
        final UUID id = UUID.randomUUID();
        when(this.parentGuard.role()).thenReturn(Role.PARENT);
        when(this.teacherGuard.role()).thenReturn(Role.TEACHER);
        new RoleRevocation(List.of(this.parentGuard, this.teacherGuard)).verify(id, Role.TEACHER);
        verify(this.teacherGuard).verifyRevocable(id);
        verify(this.parentGuard, never()).verifyRevocable(id);
    }

}
