package edu.lyra.members.api.school;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Questions other modules may ask about classrooms. Splitting the school module into its own service means
 * implementing this interface with a client; its callers do not change.
 *
 * @author Esteban Cristóbal Rodríguez
 */
public interface ClassroomDirectory {

    /**
     * Checks whether a classroom exists.
     *
     * @param classroomId the classroom's id
     *
     * @return {@code true} if it exists
     */
    boolean exists(UUID classroomId);

    /**
     * Finds a classroom's tutor.
     *
     * @param classroomId the classroom's id
     *
     * @return the tutor's id, if the classroom exists and has one
     */
    Optional<UUID> tutorOf(UUID classroomId);

    /**
     * Finds the classrooms a teacher tutors or teaches in.
     *
     * @param teacherId the teacher's id
     *
     * @return the ids of those classrooms
     */
    Set<UUID> classroomsTaughtOrTutoredBy(UUID teacherId);

}
