package edu.lyra.members.api.architecture;

import java.util.Set;
import java.util.UUID;

import com.tngtech.archunit.core.domain.AccessTarget;
import com.tngtech.archunit.core.domain.JavaAccess;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import jakarta.persistence.Entity;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Queries and commands have their own model (CQRS): commands load and change the entities of the domain through its
 * repositories, and queries select views through the {@code *ViewRepository} of their module.
 */
@AnalyzeClasses(packages = "edu.lyra.members.api", importOptions = ImportOption.DoNotIncludeTests.class)
class CqrsReadModelRulesTest {

    /**
     * A read model can only read: it has no way to save, delete or lock, and hands out no entity.
     *
     * <p>Violation: a view repository that extends {@code CrudRepository}, or a method of one that returns a
     * {@code Kid}, is {@code @Modifying} or has a {@code @Lock}
     */
    @ArchTest
    static final ArchRule theReadModelOnlyReads =
            classes().that().haveSimpleNameEndingWith("ViewRepository")
                     .should().resideInAPackage("..application").andShould().notBeAssignableTo(CrudRepository.class)
                     .andShould(new ArchCondition<>("be read-only and declare reads of views alone") {
                         @Override
                         public void check(final JavaClass repository, final ConditionEvents events) {
                             final boolean readOnly = repository.isAnnotatedWith(Transactional.class) &&
                                     repository.getAnnotationOfType(Transactional.class).readOnly();
                             events.add(new SimpleConditionEvent(repository, readOnly,
                                     "%s is not read-only".formatted(repository.getName())));
                             repository.getMethods().forEach(method -> events.add(new SimpleConditionEvent(
                                     method, onlyReads(method), "%s is no read".formatted(method.getFullName()))));
                         }
                     });

    /** Every other repository is the write model, and belongs to the domain. */
    @ArchTest
    static final ArchRule theWriteModelIsInTheDomain =
            classes().that().areAssignableTo(Repository.class).and()
                     .haveSimpleNameNotEndingWith("ViewRepository").should().resideInAPackage("..domain");

    /**
     * A command decides on what it locks and reads in its own transaction, never on a view.
     *
     * <p>Violation: a command service that asks a {@code KidViewRepository}, which may be answered by a replica
     */
    @ArchTest
    static final ArchRule commandsDoNotReadViews =
            noClasses().that().haveSimpleNameEndingWith("CommandService").should().dependOnClassesThat()
                       .haveSimpleNameEndingWith("ViewRepository");

    /**
     * Nothing that a query runs loads or touches an entity. All it may ask the write model is whether something
     * exists, or which ids there are.
     *
     * <p>Compliant: {@code KidQueryService} selects a {@code KidView}; a policy of its asks
     * {@code ClassroomDirectory.isTaughtOrTutoredBy}
     *
     * <p>Violation: a query that calls {@code kidRepository.findById}, or a getter of a {@code Kid}
     */
    @ArchTest
    static final ArchRule queriesReadTheReadModel =
            classes().that().haveSimpleNameEndingWith("QueryService")
                     .should(new ArchCondition<>("read views, and no entity") {
                         @Override
                         public void check(final JavaClass service, final ConditionEvents events) {
                             ReachedCalls.from(service.getCodeUnits()).filter(CqrsReadModelRulesTest::usesAnEntity)
                                         .forEach(access -> events.add(
                                                 SimpleConditionEvent.violated(service, access.getDescription())));
                         }
                     });

    private static boolean onlyReads(final JavaMethod method) {
        return method.getName().matches("(find|exists|count).*") && ! method.isAnnotatedWith(Lock.class) &&
               ! method.isAnnotatedWith(Modifying.class) &&
               method.getReturnType().getAllInvolvedRawTypes().stream()
                     .noneMatch(type -> type.isAnnotatedWith(Entity.class));
    }

    private static boolean usesAnEntity(final JavaAccess<?> access) {
        final JavaClass owner = access.getTargetOwner();
        if(owner.isAnnotatedWith(Entity.class)) {
            return true;
        }
        final boolean writeModel = owner.isAssignableTo(Repository.class) && owner.getPackageName().endsWith(".domain");
        return writeModel && access.getTarget() instanceof final AccessTarget.CodeUnitAccessTarget target &&
               ! saysWhetherOrWhich(target);
    }

    private static boolean saysWhetherOrWhich(final AccessTarget.CodeUnitAccessTarget target) {
        final Set<String> types = Set.of(boolean.class.getName(), long.class.getName(), Set.class.getName(),
                                         UUID.class.getName());
        return target.resolveMember().map(member -> member instanceof final JavaMethod method &&
                method.getReturnType().getAllInvolvedRawTypes().stream()
                      .allMatch(type -> types.contains(type.getName()))).orElse(false);
    }

}
