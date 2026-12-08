package edu.lyra.members.api.person;

import java.util.Collection;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Questions other modules may ask about people. Splitting the person module into its own service means
 * implementing this interface with a client; its callers do not change.
 *
 * @author Esteban Cristóbal Rodríguez
 */
public interface PersonDirectory {

    /**
     * Checks whether a person holds the parent role.
     *
     * @param personId the person's id
     *
     * @return {@code true} if that person exists and is a parent
     */
    boolean isParent(UUID personId);

    /**
     * Checks that a person is a parent and keeps them one until the caller's transaction ends. Call this before
     * linking anything to them.
     *
     * @param personId the person's id
     *
     * @return {@code true} if that person exists and is a parent
     */
    boolean lockIfParent(UUID personId);

    /**
     * Checks that a person is a teacher and keeps them one until the caller's transaction ends. Call this before
     * linking anything to them.
     *
     * @param personId the person's id
     *
     * @return {@code true} if that person exists and is a teacher
     */
    boolean lockIfTeacher(UUID personId);

    /**
     * Lists the teachers among the given persons, ordered by name.
     *
     * @param personIds the persons to look among
     * @param pageable  the requested page
     *
     * @return the page of teachers
     */
    Page<PersonSummary> findTeachers(Collection<UUID> personIds, Pageable pageable);

}
