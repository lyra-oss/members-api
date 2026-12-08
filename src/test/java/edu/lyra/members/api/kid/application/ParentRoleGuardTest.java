package edu.lyra.members.api.kid.application;

import java.util.UUID;

import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.kid.exceptions.ParentHasKidsException;
import edu.lyra.members.api.person.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ParentRoleGuardTest {

    @Mock
    private KidRepository kidRepository;

    @Test
    void guardsTheParentRole() {
        assertEquals(Role.PARENT, new ParentRoleGuard(this.kidRepository).role());
    }

    @Test
    void allowsRemovingAParentWithoutKidsAndRefusesOtherwise() {
        final UUID            id    = UUID.randomUUID();
        final ParentRoleGuard guard = new ParentRoleGuard(this.kidRepository);
        when(this.kidRepository.countByParentId(id)).thenReturn(0L, 1L);
        assertDoesNotThrow(() -> guard.verifyRevocable(id));
        assertThrows(ParentHasKidsException.class, () -> guard.verifyRevocable(id));
    }

}
