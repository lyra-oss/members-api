package edu.lyra.members.api.school.domain;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import edu.lyra.members.api.config.cache.CachedQuery;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.ListPagingAndSortingRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Spring Data repository for {@link Classroom}.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Repository
@Transactional
public interface ClassroomRepository
        extends CrudRepository<Classroom, UUID>, ListPagingAndSortingRepository<Classroom, UUID> {

    @Override
    @CachedQuery
    Page<Classroom> findAll(final Pageable pageable);

    /**
     * Finds a page of the classrooms at the given school.
     *
     * <p>The school's unique constraint is already stored in the usual order ({@code SCHOOL_ID, COURSE, GROUP_NAME}),
     * so the same index that narrows to the school also returns the rows almost sorted.
     *
     * @param schoolId the school's id
     * @param pageable the requested page, in the order of {@link Classroom#ORDER}
     *
     * @return the matching page of classrooms
     */
    @CachedQuery
    @Query(value = "select c from Classroom c where c.school.id = :schoolId",
            countQuery = "select count(c) from Classroom c where c.school.id = :schoolId")
    Page<Classroom> findBySchoolId(final @Param("schoolId") UUID schoolId, final Pageable pageable);

    /**
     * Counts the classrooms at the given school, without loading them.
     *
     * @param schoolId the school's id
     *
     * @return the number of classrooms at that school
     */
    @CachedQuery
    long countBySchoolId(final UUID schoolId);

    /**
     * Finds the ids of the classrooms that the given teacher tutors or teaches. Each half of the union has an index
     * that serves it; no index would serve an "or" across their two tables.
     *
     * @param teacherId the teacher's id
     *
     * @return the ids of the classrooms the teacher is the tutor of, or a member of the teaching staff of
     */
    @CachedQuery
    @Query(
            "select c.id from Classroom c where c.tutorId = :teacherId " +
            "union select c.id from Classroom c join c.teacherIds t where t = :teacherId"
    )
    Set<UUID> findIdsTaughtOrTutoredBy(final @Param("teacherId") UUID teacherId);

    /**
     * Checks whether the given classroom is one of the given school's.
     *
     * @param id       the classroom's id
     * @param schoolId the school's id
     *
     * @return {@code true} if it is
     */
    @CachedQuery
    boolean existsByIdAndSchoolId(final UUID id, final UUID schoolId);

    /**
     * Checks whether the given teacher tutors or teaches the given classroom.
     *
     * @param classroomId the classroom's id
     * @param teacherId   the teacher's id
     *
     * @return {@code true} if the teacher is its tutor or on its teaching staff
     */
    @CachedQuery
    @Query(
            "select case when count(c) > 0 then true else false end from Classroom c left join c.teacherIds t " +
            "where c.id = :classroomId and (c.tutorId = :teacherId or t = :teacherId)"
    )
    boolean isTaughtOrTutoredBy(
            final @Param("classroomId") UUID classroomId,
            final @Param("teacherId") UUID teacherId
    );

    /**
     * Finds a classroom and keeps it from being deleted while the caller links something to it.
     *
     * @param id the id to look for
     *
     * @return the row, if it matches, locked until the transaction ends
     */
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select c from Classroom c where c.id = :id")
    Optional<Classroom> findForShare(final @Param("id") UUID id);

    /**
     * Finds a classroom about to be deleted, waiting for anything being linked to it.
     *
     * @param id the id to look for
     *
     * @return the row, if it matches, locked until the transaction ends
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Classroom c where c.id = :id")
    Optional<Classroom> findForUpdate(final @Param("id") UUID id);

    /**
     * Checks whether the given adult directs the school the given classroom belongs to.
     *
     * @param classroomId the classroom's id
     * @param adultId    the adult's id
     *
     * @return {@code true} if they are that school's director
     */
    @CachedQuery
    @Query(
            "select case when count(c) > 0 then true else false end from Classroom c " +
            "where c.id = :classroomId and c.school.directorId = :adultId"
    )
    boolean isDirectedBy(final @Param("classroomId") UUID classroomId, final @Param("adultId") UUID adultId);

}
