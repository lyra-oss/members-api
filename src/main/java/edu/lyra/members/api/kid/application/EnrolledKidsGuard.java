package edu.lyra.members.api.kid.application;

import java.util.Locale;
import java.util.UUID;

import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.kid.exceptions.ClassroomHasKidsException;
import edu.lyra.members.api.school.ClassroomDeletionGuard;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
class EnrolledKidsGuard
        implements ClassroomDeletionGuard {

    private final KidRepository kidRepository;

    @Override
    public void verifyDeletable(final UUID classroomId) {
        final long kids = this.kidRepository.countByClassroomId(classroomId);
        if(kids > 0) {
            throw new ClassroomHasKidsException(
                    String.format(Locale.ROOT, "Classroom %s still has %d kid(s) enrolled; move or remove them " +
                                               "before deleting this classroom", classroomId, kids));
        }
    }

}
