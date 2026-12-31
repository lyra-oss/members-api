package edu.lyra.members.api.architecture;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;

import com.tngtech.archunit.core.domain.AccessTarget;
import com.tngtech.archunit.core.domain.JavaAccess;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaCodeUnit;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityManager;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

/** Commands and queries are separate use cases (CQRS): a query service only reads, and takes no lock. */
@AnalyzeClasses(packages = "edu.lyra.members.api", importOptions = ImportOption.DoNotIncludeTests.class)
class CqrsRulesTest {

    /**
     * Every service is one or the other, and its transaction says which.
     *
     * <p>Compliant: {@code @Transactional(readOnly = true) class KidQueryService}
     *
     * <p>Violation: a {@code KidService}, or a query service with a method that is {@code @Transactional}
     */
    @ArchTest
    static final ArchRule aServiceReadsOrWrites =
            classes().that().haveSimpleNameEndingWith("Service").and().resideInAPackage("..application")
                     .should(new ArchCondition<>("be a query service that only reads, or a command service") {
                         @Override
                         public void check(final JavaClass service, final ConditionEvents events) {
                             final boolean query = service.getSimpleName().endsWith("QueryService");
                             final boolean command = service.getSimpleName().endsWith("CommandService");
                             final boolean agrees = query && service.isAnnotatedWith(Transactional.class) &&
                                     service.getMethods().stream().noneMatch(Transactions::writes) &&
                                     ! Transactions.writesByDefault(service) ||
                                     command && Transactions.writesByDefault(service);
                             events.add(new SimpleConditionEvent(service, agrees,
                                     "%s is neither a query nor a command service".formatted(service.getName())));
                         }
                     });

    /**
     * Nothing that a query service runs changes a row or locks one, so that it can be answered by a read replica.
     *
     * <p>Compliant: {@code ClassroomQueryService.findById} calls {@code ClassroomRepository.findById}
     *
     * <p>Violation: a query that saves, sets a field of an entity, or calls {@code findForShare} or a {@code lockIf*}
     */
    @ArchTest
    static final ArchRule queriesChangeAndLockNothing =
            classes().that().haveSimpleNameEndingWith("QueryService")
                     .should(new ArchCondition<>("neither write nor lock") {
                         @Override
                         public void check(final JavaClass service, final ConditionEvents events) {
                             reachedFrom(service).filter(CqrsRulesTest::writesOrLocks).forEach(access ->
                                     events.add(SimpleConditionEvent.violated(service, access.getDescription())));
                         }
                     });

    // Every call that the service makes, itself or through the application's own classes and implementations.
    private static Stream<JavaAccess<?>> reachedFrom(final JavaClass service) {
        final Deque<JavaCodeUnit> pending = new ArrayDeque<>(service.getCodeUnits());
        final Set<JavaCodeUnit>   seen    = new HashSet<>();
        final Stream.Builder<JavaAccess<?>> reached = Stream.builder();
        while(! pending.isEmpty()) {
            final JavaCodeUnit unit = pending.pop();
            if(seen.add(unit)) {
                Stream.concat(unit.getMethodCallsFromSelf().stream(), unit.getMethodReferencesFromSelf().stream())
                      .forEach(access -> {
                          reached.add(access);
                          implementations(access.getTargetOwner(), access.getName()).forEach(pending::push);
                      });
            }
        }
        return reached.build();
    }

    private static Stream<JavaCodeUnit> implementations(final JavaClass owner, final String name) {
        return Stream.concat(Stream.of(owner), owner.getAllSubclasses().stream())
                     .filter(type -> type.getPackageName().startsWith("edu.lyra.members.api"))
                     .filter(type -> ! type.getPackageName().contains(".domain"))
                     .flatMap(type -> type.getCodeUnits().stream())
                     .filter(unit -> unit.getName().equals(name));
    }

    private static boolean isLockingOrModifying(final AccessTarget target) {
        return target instanceof final AccessTarget.CodeUnitAccessTarget unit && unit.resolveMember()
                .map(method -> method.isAnnotatedWith(Lock.class) || method.isAnnotatedWith(Modifying.class))
                .orElse(false);
    }

    private static boolean writesOrLocks(final JavaAccess<?> access) {
        final JavaClass owner = access.getTargetOwner();
        final String    name  = access.getName();
        if(owner.isAssignableTo(Repository.class)) {
            return name.startsWith("save") || name.startsWith("delete") || isLockingOrModifying(access.getTarget());
        }
        return name.startsWith("lock") || owner.isAnnotatedWith(Entity.class) && name.startsWith("set") ||
               owner.isAssignableTo(EntityManager.class) && ! name.startsWith("find");
    }

}
