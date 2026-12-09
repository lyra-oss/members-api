package edu.lyra.members.api.school;

import java.util.UUID;

/**
 * Implemented by modules that depend on classrooms, so that a classroom cannot be deleted while something
 * still depends on it. Every guard is asked before a classroom is deleted.
 *
 * @author Esteban Cristóbal Rodríguez
 */
public interface ClassroomDeletionGuard {

    /**
     * Refuses the deletion of a classroom if something still depends on it.
     *
     * @param classroomId the classroom's id
     *
     * @throws edu.lyra.members.api.exceptions.ConflictException if the classroom cannot be deleted yet
     */
    void verifyDeletable(UUID classroomId);

}
