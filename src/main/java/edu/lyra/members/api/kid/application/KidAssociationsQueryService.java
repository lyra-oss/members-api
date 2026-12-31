package edu.lyra.members.api.kid.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.AdultDirectory;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.school.ClassroomDirectory;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

import static edu.lyra.members.api.config.security.Permission.CLASSROOMS_READ;
import static edu.lyra.members.api.config.security.Permission.KIDS_READ;
import static edu.lyra.members.api.config.security.Permission.PARENTS_READ;

/**
 * Reads what links a kid to a parent and to a classroom, whatever protocol the request arrived through.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Transactional(readOnly = true)
public class KidAssociationsQueryService {

    private final KidRepository         kidRepository;
    private final AdultDirectory        adultDirectory;
    private final ClassroomDirectory    classroomDirectory;
    private final KidMapper             mapper;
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
        AuthenticatedPrincipal.requirePermission(PARENTS_READ, KIDS_READ);
        if(! this.adultDirectory.isParent(parentId)) {
            return Optional.empty();
        }
        this.policy.authorizeParentListing(parentId);
        return Optional.of(
                this.kidRepository.findByParentId(parentId, Kid.ORDER.of(pageable)).map(this.mapper::toView));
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
        AuthenticatedPrincipal.requirePermission(CLASSROOMS_READ, KIDS_READ);
        if(! this.classroomDirectory.belongsTo(classroomId, schoolId)) {
            return Optional.empty();
        }
        this.policy.authorizeClassroomListing(classroomId);
        return Optional.of(this.kidRepository.findByClassroomId(classroomId, Kid.ORDER.of(pageable))
                                             .map(this.mapper::toView));
    }

}
