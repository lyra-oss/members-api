package edu.lyra.members.api.adult.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.adult.domain.AdultRepository;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

import static edu.lyra.members.api.config.security.Permission.ADULTS_READ;
import static edu.lyra.members.api.config.security.Permission.PARENTS_READ;

/**
 * Reads parents, whatever protocol the request arrived through.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Transactional(readOnly = true)
public class ParentQueryService {

    private final AdultRepository adultRepository;
    private final AdultMapper     mapper;
    private final ParentPolicy    policy;

    /**
     * Finds a parent by id.
     *
     * @param id the parent's id
     *
     * @return the parent, if there is one
     */
    public Optional<AdultView> findById(final UUID id) {
        AuthenticatedPrincipal.requirePermission(PARENTS_READ);
        return this.adultRepository.findByIdAndParentTrue(id).map(parent -> {
            this.policy.authorizeRead(parent);
            return this.mapper.toView(parent);
        });
    }

    /**
     * Lists parents.
     *
     * @param pageable the requested page
     *
     * @return the page of parents
     */
    public Page<AdultView> findAll(final Pageable pageable) {
        AuthenticatedPrincipal.requirePermission(PARENTS_READ, ADULTS_READ);
        this.policy.authorizeListing();
        return this.adultRepository.findByParentTrue(Adult.ORDER.of(pageable)).map(this.mapper::toView);
    }

}
