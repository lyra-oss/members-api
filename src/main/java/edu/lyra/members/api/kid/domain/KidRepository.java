package edu.lyra.members.api.kid.domain;

import java.util.Collection;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.ListPagingAndSortingRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Spring Data repository for {@link Kid}.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Repository
@Transactional
public interface KidRepository
        extends CrudRepository<Kid, UUID>, ListPagingAndSortingRepository<Kid, UUID> {

    /**
     * Finds a page of the given parent's kids, ordered by name.
     *
     * @param parentId the parent's id
     * @param pageable the requested page
     *
     * @return the matching page of kids
     */
    Page<Kid> findByParentIdOrderByNameAsc(final UUID parentId, final Pageable pageable);

    /**
     * Counts the kids linked to the given parent.
     *
     * <p>Callers that only need to know whether a parent still has kids must use this instead of walking an
     * association, so the database answers with a count rather than the application loading every row.
     *
     * @param parentId the parent's id
     *
     * @return the number of kids linked to that parent
     */
    long countByParentId(final UUID parentId);

    /**
     * Counts the kids enrolled in the given classroom.
     *
     * <p>Callers that only need to know whether a classroom still has kids must use this instead of walking an
     * association, so the database answers with a count rather than the application loading every row.
     *
     * @param classroomId the classroom's id
     *
     * @return the number of kids enrolled in that classroom
     */
    long countByClassroomId(final UUID classroomId);

    /**
     * Finds a page of the kids enrolled in any of the given classrooms, ordered by name.
     *
     * @param classroomIds the classrooms' ids
     * @param pageable     the requested page
     *
     * @return the matching page of kids
     */
    Page<Kid> findByClassroomIdInOrderByNameAsc(final Collection<UUID> classroomIds, final Pageable pageable);

}
