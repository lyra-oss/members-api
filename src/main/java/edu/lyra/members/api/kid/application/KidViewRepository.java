package edu.lyra.members.api.kid.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.config.cache.CachedQuery;
import edu.lyra.members.api.kid.domain.Kid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

/**
 * The read model of kids: what the queries show of them, selected as it is shown.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Transactional(readOnly = true)
interface KidViewRepository extends Repository<Kid, UUID> {

    String VIEW = "select new edu.lyra.members.api.kid.application.KidView(" +
                  "k.id, k.name, k.surname, k.birthdate, k.parentId, k.classroomId) from Kid k";
    String COUNT = "select count(k) from Kid k";

    /** The kid. */
    @CachedQuery
    @Query(VIEW + " where k.id = :id")
    Optional<KidView> findById(final @Param("id") UUID id);

    /** Every kid. */
    @CachedQuery
    @Query(value = VIEW, countQuery = COUNT)
    Page<KidView> findAll(final Pageable pageable);

    /** The parent's kids. */
    @CachedQuery
    @Query(value = VIEW + " where k.parentId = :parentId", countQuery = COUNT + " where k.parentId = :parentId")
    Page<KidView> findByParentId(final @Param("parentId") UUID parentId, final Pageable pageable);

    /** The kids enrolled in the classroom. */
    @CachedQuery
    @Query(value = VIEW + " where k.classroomId = :classroomId",
            countQuery = COUNT + " where k.classroomId = :classroomId")
    Page<KidView> findByClassroomId(final @Param("classroomId") UUID classroomId, final Pageable pageable);

}
