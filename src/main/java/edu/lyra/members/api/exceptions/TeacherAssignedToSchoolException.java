package edu.lyra.members.api.exceptions;

import lombok.experimental.StandardException;

/**
 * Thrown when a teacher is deleted, or has the teacher role revoked, while still assigned to a school.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@StandardException
public class TeacherAssignedToSchoolException
        extends RuntimeException {}
