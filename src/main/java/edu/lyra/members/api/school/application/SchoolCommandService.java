package edu.lyra.members.api.school.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.config.jpa.RetryOnConflict;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import edu.lyra.members.api.config.security.SecurityEvents;
import edu.lyra.members.api.config.security.SecurityEvents.Deleted;
import edu.lyra.members.api.school.domain.School;
import edu.lyra.members.api.school.domain.SchoolRepository;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import static edu.lyra.members.api.config.security.Permission.SCHOOLS_CREATE;
import static edu.lyra.members.api.config.security.Permission.SCHOOLS_DELETE;
import static edu.lyra.members.api.config.security.Permission.SCHOOLS_UPDATE;

/**
 * Changes schools, whatever protocol the request arrived through.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Slf4j
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Validated
@Transactional
@RetryOnConflict
public class SchoolCommandService {

    private final SchoolRepository repository;
    private final SchoolMapper     mapper;
    private final SchoolPolicy     policy;

    /**
     * Creates a school.
     *
     * @param command the new school's data
     *
     * @return the created school
     */
    public SchoolView create(final @Valid SchoolCommand command) {
        AuthenticatedPrincipal.requirePermission(SCHOOLS_CREATE);
        this.policy.authorizeCreate();
        final School saved = this.repository.save(this.mapper.toEntity(command));
        log.debug("Created school {}", saved.getId());
        return this.mapper.toView(saved);
    }

    /**
     * Updates a school.
     *
     * @param id      the school's id
     * @param command the changes
     *
     * @return the updated school, if it exists
     */
    public Optional<SchoolView> update(final UUID id, final @Valid SchoolCommand command) {
        AuthenticatedPrincipal.requirePermission(SCHOOLS_UPDATE);
        return this.repository.findById(id).map(school -> {
            this.policy.authorizeUpdate(school);
            this.mapper.update(command, school);
            return this.mapper.toView(this.repository.save(school));
        });
    }

    /**
     * Deletes a school that has neither classrooms nor staff.
     *
     * @param id the school's id
     *
     * @return {@code false} if there is no such school
     */
    public boolean delete(final UUID id) {
        AuthenticatedPrincipal.requirePermission(SCHOOLS_DELETE);
        final Optional<School> found = this.repository.findById(id);
        if(found.isEmpty()) {
            return false;
        }
        final School school = found.get();
        this.policy.authorizeDelete(school);
        this.repository.delete(school);
        SecurityEvents.deleted(Deleted.SCHOOL, id);
        return true;
    }

}
