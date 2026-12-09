package edu.lyra.members.api.kid.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.AdultDirectory;
import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.school.ClassroomDirectory;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages what links a kid to a parent and to a classroom, whatever protocol the request arrived through.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Slf4j
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Transactional(readOnly = true)
public class KidAssociationsService {

    private final KidRepository      kidRepository;
    private final AdultDirectory    adultDirectory;
    private final ClassroomDirectory classroomDirectory;
    private final KidMapper          mapper;
    private final KidAssociationsPolicy policy;

    /**
     * Lists a parent's kids.
     *
     * @param parentId the parent's id
     * @param pageable the requested page
     *
     * @return the page of kids, or empty if there is no such parent
     */
    public Optional<Page<KidView>> findByParent(final UUID parentId, final Pageable pageable) {
        if(! this.adultDirectory.isParent(parentId)) {
            return Optional.empty();
        }
        this.policy.authorizeParentListing(parentId);
        return Optional.of(
                this.kidRepository.findByParentIdOrderByNameAsc(parentId, pageable).map(this.mapper::toView));
    }

    /**
     * Links an existing kid to a parent.
     *
     * @param parentId the parent's id
     * @param kidId    the kid's id
     *
     * @return {@code false} if there is no such parent or kid
     */
    @Transactional
    public boolean bindParent(final UUID parentId, final UUID kidId) {
        final Optional<Kid> kid = this.kidRepository.findById(kidId);
        if(kid.isEmpty() || ! this.adultDirectory.lockIfParent(parentId)) {
            return false;
        }
        this.policy.authorizeBinding(kid.get(), parentId);
        kid.get().setParentId(parentId);
        this.kidRepository.save(kid.get());
        log.debug("Bound kid {} to parent {}", kidId, parentId);
        return true;
    }

    /**
     * Enrols a kid in a classroom.
     *
     * @param classroomId the classroom's id
     * @param kidId       the kid's id
     *
     * @return {@code false} if there is no such classroom or kid
     */
    @Transactional
    public boolean enroll(final UUID classroomId, final UUID kidId) {
        final Optional<Kid> kid = this.kidRepository.findById(kidId);
        if(kid.isEmpty() || ! this.classroomDirectory.lockIfExists(classroomId)) {
            return false;
        }
        this.policy.authorizeEnrolment(kid.get(), classroomId);
        kid.get().setClassroomId(classroomId);
        this.kidRepository.save(kid.get());
        return true;
    }

    /**
     * Takes a kid out of a classroom.
     *
     * @param classroomId the classroom's id
     * @param kidId       the kid's id
     *
     * @return {@code false} if the kid is not enrolled in that classroom
     */
    @Transactional
    public boolean unenroll(final UUID classroomId, final UUID kidId) {
        final Optional<Kid> found = this.kidRepository.findById(kidId)
                .filter(kid -> classroomId.equals(kid.getClassroomId()));
        if(found.isEmpty()) {
            return false;
        }
        this.policy.authorizeUnenrolment(classroomId);
        found.get().setClassroomId(null);
        this.kidRepository.save(found.get());
        return true;
    }

    /**
     * Lists the kids of one of a school's classrooms.
     *
     * @param schoolId    the school's id
     * @param classroomId the classroom's id
     * @param pageable    the requested page
     *
     * @return the page of kids, or empty if the school has no such classroom
     */
    public Optional<Page<KidView>> findByClassroom(
            final UUID schoolId,
            final UUID classroomId,
            final Pageable pageable
    ) {
        if(! this.classroomDirectory.belongsTo(classroomId, schoolId)) {
            return Optional.empty();
        }
        this.policy.authorizeClassroomListing(classroomId);
        return Optional.of(this.kidRepository.findByClassroomIdOrderByNameAsc(classroomId, pageable)
                                             .map(this.mapper::toView));
    }

}
