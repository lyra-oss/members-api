package edu.lyra.members.api.kid.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.kid.domain.KidRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

import static edu.lyra.members.api.config.security.Permission.KIDS_READ;

/**
 * Reads kids, whatever protocol the request arrived through.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Transactional(readOnly = true)
public class KidQueryService {

    private final KidRepository kidRepository;
    private final KidMapper     mapper;
    private final KidPolicy     policy;

    /**
     * Finds a kid by id.
     *
     * @param id the kid's id
     *
     * @return the kid, if they exist
     */
    public Optional<KidView> findById(final UUID id) {
        AuthenticatedPrincipal.requirePermission(KIDS_READ);
        return this.kidRepository.findById(id).map(kid -> {
            this.policy.authorizeRead(kid);
            return this.mapper.toView(kid);
        });
    }

    /**
     * Lists the caller's own kids, or every kid for an admin. An application calling on its own behalf has no kids,
     * and is refused.
     *
     * @param pageable the requested page
     *
     * @return the page of kids
     */
    public Page<KidView> findAll(final Pageable pageable) {
        AuthenticatedPrincipal.requirePermission(KIDS_READ);
        return this.findOwnOrAll(pageable).map(this.mapper::toView);
    }

    private Page<Kid> findOwnOrAll(final Pageable pageable) {
        if(AuthenticatedPrincipal.isAdmin()) {
            return this.kidRepository.findAll(Kid.ORDER.of(pageable));
        }
        return this.kidRepository.findByParentId(AuthenticatedPrincipal.requireCurrentId(), Kid.ORDER.of(pageable));
    }

}
