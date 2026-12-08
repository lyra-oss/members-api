package edu.lyra.members.api.school;

import java.util.Optional;
import java.util.UUID;

/**
 * Questions other modules may ask about classrooms. Splitting the school module into its own service means
 * implementing this interface with a client; its callers do not change.
 *
 * @author Esteban Cristóbal Rodríguez
 */
public interface ClassroomDirectory {

    /**
     * Checks that a classroom exists and keeps it from being deleted until the caller's transaction ends. Call this
     * before linking anything to it.
     *
     * @param classroomId the classroom's id
     *
     * @return {@code true} if it exists
     */
    boolean lockIfExists(UUID classroomId);

    /**
     * Finds a classroom's tutor.
     *
     * @param classroomId the classroom's id
     *
     * @return the tutor's id, if the classroom exists and has one
     */
    Optional<UUID> tutorOf(UUID classroomId);

    /**
     * Checks whether a classroom belongs to a school.
     *
     * @param classroomId the classroom's id
     * @param schoolId    the school's id
     *
     * @return {@code true} if the classroom exists and is one of that school's
     */
    boolean belongsTo(UUID classroomId, UUID schoolId);

    /**
     * Checks whether a teacher tutors a classroom or is on its teaching staff.
     *
     * @param classroomId the classroom's id
     * @param teacherId   the teacher's id
     *
     * @return {@code true} if the teacher is the tutor or teaches there
     */
    boolean isTaughtOrTutoredBy(UUID classroomId, UUID teacherId);

    /**
     * Checks whether a person directs the school a classroom belongs to.
     *
     * @param classroomId the classroom's id
     * @param personId    the person's id
     *
     * @return {@code true} if they are that school's director
     */
    boolean isDirectedBy(UUID classroomId, UUID personId);

}
