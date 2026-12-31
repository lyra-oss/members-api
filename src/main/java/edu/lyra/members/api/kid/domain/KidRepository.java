package edu.lyra.members.api.kid.domain;

import java.util.UUID;

import edu.lyra.members.api.config.cache.CachedQuery;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.ListPagingAndSortingRepository;
import org.springframework.data.repository.query.Param;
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

    @Override
    @CachedQuery
    Page<Kid> findAll(final Pageable pageable);

    /**
     * Finds a page of the given parent's kids.
     *
     * @param parentId the parent's id
     * @param pageable the requested page, in the order of {@link Kid#ORDER}
     *
     * @return the matching page of kids
     */
    @CachedQuery
    @Query(value = "select k from Kid k where k.parentId = :parentId",
            countQuery = "select count(k) from Kid k where k.parentId = :parentId")
    Page<Kid> findByParentId(final @Param("parentId") UUID parentId, final Pageable pageable);

    /**
     * Counts the kids linked to the given parent, without loading them.
     *
     * @param parentId the parent's id
     *
     * @return the number of kids linked to that parent
     */
    @CachedQuery
    long countByParentId(final UUID parentId);

    /**
     * Counts the kids enrolled in the given classroom, without loading them.
     *
     * @param classroomId the classroom's id
     *
     * @return the number of kids enrolled in that classroom
     */
    @CachedQuery
    long countByClassroomId(final UUID classroomId);

    /**
     * Finds a page of the kids enrolled in the given classroom.
     *
     * @param classroomId the classroom's id
     * @param pageable    the requested page, in the order of {@link Kid#ORDER}
     *
     * @return the matching page of kids
     */
    @CachedQuery
    @Query(value = "select k from Kid k where k.classroomId = :classroomId",
            countQuery = "select count(k) from Kid k where k.classroomId = :classroomId")
    Page<Kid> findByClassroomId(final @Param("classroomId") UUID classroomId, final Pageable pageable);

}
