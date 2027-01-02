package edu.lyra.members.api.adult.application;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Predicate;

import edu.lyra.members.api.adult.Role;
import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.adult.domain.AdultRepository;
import edu.lyra.members.api.config.security.SecurityEvents.Held;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

// What differs between the parent role and the teacher role on an adult.
@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
enum RoleFlag {

    /** Can have kids. */
    PARENT(Role.PARENT, Held.PARENT, Adult::isParent, Adult::setParent, Adult::setParentRevoked,
           AdultRepository::findByIdAndParentTrue, AdultRepository::findParentForUpdate),
    /** Can work at a school. */
    TEACHER(Role.TEACHER, Held.TEACHER, Adult::isTeacher, Adult::setTeacher, Adult::setTeacherRevoked,
            AdultRepository::findByIdAndTeacherTrue, AdultRepository::findTeacherForUpdate);

    private final Role                                               role;
    private final Held                                               held;
    private final Predicate<Adult>                                   flag;
    private final BiConsumer<Adult, Boolean>                         flagSetter;
    private final BiConsumer<Adult, Boolean>                         revokedSetter;
    private final BiFunction<AdultRepository, UUID, Optional<Adult>> finder;
    private final BiFunction<AdultRepository, UUID, Optional<Adult>> lockingFinder;

    boolean isHeldBy(final Adult adult) {
        return this.flag.test(adult);
    }

    void set(final Adult adult, final boolean holds) {
        this.flagSetter.accept(adult, holds);
    }

    void setRevoked(final Adult adult, final boolean revoked) {
        this.revokedSetter.accept(adult, revoked);
    }

    Optional<Adult> find(final AdultRepository repository, final UUID id) {
        return this.finder.apply(repository, id);
    }

    // Takes the write lock: for removing the role.
    Optional<Adult> findForUpdate(final AdultRepository repository, final UUID id) {
        return this.lockingFinder.apply(repository, id);
    }

    String label() {
        return this.name().toLowerCase(Locale.ROOT);
    }

}
