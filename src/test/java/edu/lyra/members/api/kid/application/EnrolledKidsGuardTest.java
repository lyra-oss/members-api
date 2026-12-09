package edu.lyra.members.api.kid.application;

import java.util.UUID;

import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.kid.exceptions.ClassroomHasKidsException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EnrolledKidsGuardTest {

    @Mock
    private KidRepository kidRepository;

    @Test
    void allowsDeletingAnEmptyClassroomAndRefusesOtherwise() {
        final UUID              id    = UUID.randomUUID();
        final EnrolledKidsGuard guard = new EnrolledKidsGuard(this.kidRepository);
        when(this.kidRepository.countByClassroomId(id)).thenReturn(0L, 1L);
        assertDoesNotThrow(() -> guard.verifyDeletable(id));
        assertThrows(ClassroomHasKidsException.class, () -> guard.verifyDeletable(id));
    }

}
