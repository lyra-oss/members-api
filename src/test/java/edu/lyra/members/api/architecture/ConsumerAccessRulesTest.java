package edu.lyra.members.api.architecture;

import java.util.Set;
import java.util.stream.Stream;

import com.tngtech.archunit.core.domain.AccessTarget;
import com.tngtech.archunit.core.domain.JavaAccess;
import com.tngtech.archunit.core.domain.JavaCodeUnit;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import edu.lyra.members.api.AccessModel;
import org.junit.jupiter.api.Tag;

import static com.tngtech.archunit.base.DescribedPredicate.describe;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;

// Holds the use cases to infra/auth0/access-model.yaml: tagged for the Terraform-only run (see InfrastructureFixture).
@Tag("infra")
@AnalyzeClasses(packages = "edu.lyra.members.api", importOptions = ImportOption.DoNotIncludeTests.class)
class ConsumerAccessRulesTest {

    private static final Set<String> CONSUMER = AccessModel.load().consumerPermissions();
    private static final Set<String> LIMITS   = Set.of("mayRead", "isApplication");

    /**
     * What an application may be granted lets it run open reads only: a use case that changes something, or that asks
     * a policy who the caller is, takes at least one permission that no consumer may hold. Granting a consumer a
     * permission is then enough to know what it can do.
     *
     * <p>Compliant: {@code SchoolQueryService.findAll} reads and asks no policy, so {@code schools.read} may be granted
     *
     * <p>Violation: adding {@code kids.read} to the consumers, whose use cases ask {@code KidPolicy}
     */
    @ArchTest
    static final ArchRule whatAConsumerMayRunIsAnOpenRead =
            methods().that().areDeclaredInClassesThat().haveSimpleNameEndingWith("Service").and().arePublic()
                     .and(describe("a consumer may run", ConsumerAccessRulesTest::isOpenToAConsumer))
                     .should(new ArchCondition<>("only read, and ask no policy") {
                         @Override
                         public void check(final JavaMethod method, final ConditionEvents events) {
                             final boolean writes = Transactions.writes(method);
                             final boolean guarded = method.getMethodCallsFromSelf().stream().anyMatch(
                                     call -> call.getTargetOwner().getSimpleName().endsWith("Policy"));
                             events.add(new SimpleConditionEvent(method, ! writes && ! guarded,
                                     "a consumer may run %s, which writes or asks a policy"
                                             .formatted(method.getFullName())));
                         }
                     });

    /**
     * A consumer reads its own school's alone, so every read it may run asks what limits it: the principal, or a scope
     * another module implements.
     *
     * <p>Compliant: {@code SchoolQueryService.findById} drops a school that the caller may not read
     *
     * <p>Violation: a new list of classrooms that returns those of every school
     */
    @ArchTest
    static final ArchRule whatAConsumerMayRunIsLimitedToItsSchool =
            methods().that().areDeclaredInClassesThat().haveSimpleNameEndingWith("Service").and().arePublic()
                     .and(describe("a consumer may run", ConsumerAccessRulesTest::isOpenToAConsumer))
                     .should(new ArchCondition<>("ask which school the caller is limited to") {
                         @Override
                         public void check(final JavaMethod method, final ConditionEvents events) {
                             events.add(new SimpleConditionEvent(method, asksForTheLimit(method, 1),
                                     "%s does not limit a consumer to its school".formatted(method.getFullName())));
                         }
                     });

    // Directly, or through a private method of the same class.
    private static boolean asksForTheLimit(final JavaCodeUnit method, final int depth) {
        final Stream<JavaAccess<?>> used = Stream.concat(method.getMethodCallsFromSelf().stream(),
                                                         method.getMethodReferencesFromSelf().stream());
        return used.anyMatch(access ->
                LIMITS.contains(access.getName()) || depth > 0 && access.getTargetOwner().equals(method.getOwner()) &&
                        access.getTarget() instanceof final AccessTarget.CodeUnitAccessTarget target &&
                        target.resolveMember().map(own -> own instanceof final JavaCodeUnit unit &&
                                asksForTheLimit(unit, depth - 1)).orElse(false));
    }

    private static boolean isOpenToAConsumer(final JavaMethod method) {
        return CONSUMER.containsAll(UseCaseRulesTest.permissionsOf(method));
    }

}
