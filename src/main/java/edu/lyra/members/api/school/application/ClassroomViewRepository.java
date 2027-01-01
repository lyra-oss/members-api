package edu.lyra.members.api.school.application;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import edu.lyra.members.api.school.domain.Classroom;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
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
    Optional<ClassroomView> findViewById(final UUID id);

    /** The classroom, if it is the school's. */
    Optional<ClassroomView> findViewByIdAndSchoolId(final UUID id, final UUID schoolId);

    /** Every classroom. */
    Page<ClassroomView> findViewsBy(final Pageable pageable);

    /** The school's classrooms. */
    Page<ClassroomView> findViewsBySchoolId(final UUID schoolId, final Pageable pageable);

    /** The id of the classroom's school. */
    @Query("select c.school.id from Classroom c where c.id = :id")
    Optional<UUID> findSchoolId(final @Param("id") UUID id);

    /** The ids of the classroom's teachers, the tutor not counted. */
    @Query("select t from Classroom c join c.teacherIds t where c.id = :id")
    Set<UUID> findTeacherIds(final @Param("id") UUID id);

}
