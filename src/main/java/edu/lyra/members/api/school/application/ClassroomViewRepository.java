package edu.lyra.members.api.school.application;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import edu.lyra.members.api.config.cache.CachedQuery;
import edu.lyra.members.api.school.domain.Classroom;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.transaction.annotation.Transactional;

/**
 * The read model of classrooms: what the queries show of them, selected as it is shown.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Transactional(readOnly = true)
interface ClassroomViewRepository extends Repository<Classroom, UUID> {

    // Derived, so that Spring Data builds them with the Criteria API: "group" is a reserved word of JPQL.

    /** The classroom. */
    @CachedQuery
    Optional<ClassroomView> findViewById(final UUID id);

    /** The classroom, if it is the school's. */
    @CachedQuery
    Optional<ClassroomView> findViewByIdAndSchoolId(final UUID id, final UUID schoolId);

    /** Every classroom. */
    default Page<ClassroomView> findViews(final Pageable pageable) {
        return PageableExecutionUtils.getPage(this.findViewsBy(pageable), pageable, this::countViewsBy);
    }

    /** The school's classrooms. */
    default Page<ClassroomView> findViewsOfSchool(final UUID schoolId, final Pageable pageable) {
        return PageableExecutionUtils.getPage(this.findViewsBySchoolId(schoolId, pageable), pageable,
                                              () -> this.countViewsBySchoolId(schoolId));
    }

    // Spring Data counts a derived query's pages past the cache, so each page is a list and a count, both cached.

    /** A page's worth of classrooms. */
    @CachedQuery
    List<ClassroomView> findViewsBy(final Pageable pageable);

    /** How many classrooms there are. */
    @CachedQuery
    long countViewsBy();

    /** A page's worth of the school's classrooms. */
    @CachedQuery
    List<ClassroomView> findViewsBySchoolId(final UUID schoolId, final Pageable pageable);

    /** How many classrooms the school has. */
    @CachedQuery
    long countViewsBySchoolId(final UUID schoolId);

    /** The id of the classroom's school. */
    @CachedQuery
    @Query("select c.school.id from Classroom c where c.id = :id")
    Optional<UUID> findSchoolId(final @Param("id") UUID id);

    /** The ids of the classroom's teachers, the tutor not counted. */
    @CachedQuery
    @Query("select t from Classroom c join c.teacherIds t where c.id = :id")
    Set<UUID> findTeacherIds(final @Param("id") UUID id);

}
