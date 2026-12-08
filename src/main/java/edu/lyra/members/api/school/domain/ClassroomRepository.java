package edu.lyra.members.api.school.domain;

import java.util.Optional;
import java.util.UUID;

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

    /**
     * Finds a page of the classrooms at the given school, ordered by course and then group.
     *
     * <p>That order is the one the school's unique constraint is already stored in
     * ({@code SCHOOL_ID, COURSE, GROUP_NAME}), so the same index that narrows to the school also returns the rows
     * sorted and the database does no sort of its own. It also makes paging deterministic: without an order,
     * {@code LIMIT}/{@code OFFSET} may repeat a row on one page and skip it on the next.
     *
     * @param schoolId the school's id
     * @param pageable the requested page
     *
     * @return the matching page of classrooms
     */
    Page<Classroom> findBySchoolIdOrderByCourseAscGroupAsc(final UUID schoolId, final Pageable pageable);

    /**
     * Counts the classrooms at the given school.
     *
     * <p>Callers that only need to know whether a school still has classrooms must use this instead of walking an
     * association, so the database answers with a count rather than the application loading every row.
     *
     * @param schoolId the school's id
     *
     * @return the number of classrooms at that school
     */
    long countBySchoolId(final UUID schoolId);

    /**
     * Checks whether the given teacher tutors or teaches at least one classroom.
     *
     * @param teacherId the teacher's id
     *
     * @return {@code true} if the teacher is the tutor of, or a member of the teaching staff of, at least one
     * classroom; {@code false} otherwise
     */
    @Query(
            "select case when count(c) > 0 then true else false end from Classroom c left join c.teacherIds t " +
            "where c.tutorId = :teacherId or t = :teacherId"
    )
    boolean existsByTutorIdOrTeacherIds(final @Param("teacherId") UUID teacherId);

    /**
     * Checks whether the given classroom is one of the given school's.
     *
     * @param id       the classroom's id
     * @param schoolId the school's id
     *
     * @return {@code true} if it is
     */
    boolean existsByIdAndSchoolId(final UUID id, final UUID schoolId);

    /**
     * Checks whether the given teacher tutors or teaches the given classroom.
     *
     * @param classroomId the classroom's id
     * @param teacherId   the teacher's id
     *
     * @return {@code true} if the teacher is its tutor or on its teaching staff
     */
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
     * Checks whether the given person directs the school the given classroom belongs to.
     *
     * @param classroomId the classroom's id
     * @param personId    the person's id
     *
     * @return {@code true} if they are that school's director
     */
    @Query(
            "select case when count(c) > 0 then true else false end from Classroom c " +
            "where c.id = :classroomId and c.school.directorId = :personId"
    )
    boolean isDirectedBy(final @Param("classroomId") UUID classroomId, final @Param("personId") UUID personId);

}
