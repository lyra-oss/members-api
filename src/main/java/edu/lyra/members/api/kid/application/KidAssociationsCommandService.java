package edu.lyra.members.api.kid.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.AdultDirectory;
import edu.lyra.members.api.config.jpa.RetryOnConflict;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.config.security.SecurityEvents;
import edu.lyra.members.api.config.security.SecurityEvents.Held;
import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.school.ClassroomDirectory;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;

import static edu.lyra.members.api.config.security.Permission.CLASSROOMS_UPDATE;
import static edu.lyra.members.api.config.security.Permission.PARENTS_UPDATE;

/**
 * Changes what links a kid to a parent and to a classroom, whatever protocol the request arrived through.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Slf4j
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Transactional
@RetryOnConflict
public class KidAssociationsCommandService {

    private final KidRepository         kidRepository;
    private final AdultDirectory        adultDirectory;
    private final ClassroomDirectory    classroomDirectory;
    private final KidAssociationsPolicy policy;

    /**
     * Links an existing kid to a parent.
     *
     * @param parentId the parent's id
     * @param kidId    the kid's id
     *
     * @return {@code false} if there is no such parent or kid
     */
    public boolean bindParent(final UUID parentId, final UUID kidId) {
        AuthenticatedPrincipal.requirePermission(PARENTS_UPDATE);
        final Optional<Kid> kid = this.kidRepository.findById(kidId);
        if(kid.isEmpty() || ! this.adultDirectory.lockIfParent(parentId)) {
            return false;
        }
        this.policy.authorizeBinding(kid.get(), parentId);
        SecurityEvents.passed(Held.PARENT, kid.get().getParentId(), parentId, kidId);
        kid.get().setParentId(parentId);
        this.kidRepository.save(kid.get());
        log.debug("Bound kid {} to parent {}", kidId, parentId);
        return true;
    }

    /**
     * Enrolls a kid in a classroom.
     *
     * @param classroomId the classroom's id
     * @param kidId       the kid's id
     *
     * @return {@code false} if there is no such classroom or kid
     */
    public boolean enroll(final UUID classroomId, final UUID kidId) {
        AuthenticatedPrincipal.requirePermission(CLASSROOMS_UPDATE);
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
    public boolean unenroll(final UUID classroomId, final UUID kidId) {
        AuthenticatedPrincipal.requirePermission(CLASSROOMS_UPDATE);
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

}
