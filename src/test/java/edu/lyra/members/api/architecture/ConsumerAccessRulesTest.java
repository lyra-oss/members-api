package edu.lyra.members.api.architecture;

import java.util.Set;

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
import org.springframework.transaction.annotation.Transactional;

import static com.tngtech.archunit.base.DescribedPredicate.describe;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;

// Holds the use cases to infra/auth0/access-model.yaml: tagged for the Terraform-only run (see InfrastructureFixture).
@Tag("infra")
@AnalyzeClasses(packages = "edu.lyra.members.api", importOptions = ImportOption.DoNotIncludeTests.class)
class ConsumerAccessRulesTest {

    private static final Set<String> CONSUMER = AccessModel.load().consumerPermissions();

    /**
     * What an application may be granted lets it run open reads only: a use case that changes something, or that asks
     * a policy who the caller is, takes at least one permission that no consumer may hold. Granting a consumer a
     * permission is then enough to know what it can do.
     *
     * <p>Compliant: {@code SchoolService.findAll} reads and asks no policy, so {@code schools.read} may be granted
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
                             final boolean writes = method.isAnnotatedWith(Transactional.class) &&
                                     ! method.getAnnotationOfType(Transactional.class).readOnly();
                             final boolean guarded = method.getMethodCallsFromSelf().stream().anyMatch(
                                     call -> call.getTargetOwner().getSimpleName().endsWith("Policy"));
                             events.add(new SimpleConditionEvent(method, ! writes && ! guarded,
                                     "a consumer may run %s, which writes or asks a policy"
                                             .formatted(method.getFullName())));
                         }
                     });

    private static boolean isOpenToAConsumer(final JavaMethod method) {
        return CONSUMER.containsAll(UseCaseRulesTest.permissionsOf(method));
    }

}
