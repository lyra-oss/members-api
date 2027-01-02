package edu.lyra.members.api.adult;

import java.util.Collection;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Questions other modules may ask about people. Splitting the adult module into its own service means
 * implementing this interface with a client; its callers do not change.
 *
 * @author Esteban Cristóbal Rodríguez
 */
public interface AdultDirectory {

    /**
     * Checks whether an adult holds the parent role.
     *
     * @param adultId the adult's id
     *
     * @return {@code true} if that adult exists and is a parent
     */
    boolean isParent(UUID adultId);

    /**
     * Checks that an adult is a parent and keeps them one until the caller's transaction ends. Call this before
     * linking anything to them.
     *
     * @param adultId the adult's id
     *
     * @return {@code true} if that adult exists and is a parent
     */
    boolean lockIfParent(UUID adultId);

    /**
     * Checks that an adult is a teacher and keeps them one until the caller's transaction ends. Call this before
     * linking anything to them.
     *
     * @param adultId the adult's id
     *
     * @return {@code true} if that adult exists and is a teacher
     */
    boolean lockIfTeacher(UUID adultId);

    /**
     * Lists the teachers among the given adults, ordered by name. Only an admin or a teacher gets their e-mail
     * addresses, and may sort by them.
     *
     * @param adultIds the adults to look among
     * @param pageable  the requested page
     *
     * @return the page of teachers
     */
    Page<AdultSummary> findTeachers(Collection<UUID> adultIds, Pageable pageable);

}
