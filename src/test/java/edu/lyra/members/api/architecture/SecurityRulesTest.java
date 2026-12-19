package edu.lyra.members.api.architecture;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaMethodCall;
import com.tngtech.archunit.core.domain.properties.CanBeAnnotated;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import edu.lyra.members.api.AccessModel;
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.junit.jupiter.api.Tag;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;

import static com.tngtech.archunit.base.DescribedPredicate.describe;
import static com.tngtech.archunit.core.domain.properties.CanBeAnnotated.Predicates.annotatedWith;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;

// Holds the endpoints to infra/auth0/access-model.yaml: tagged for the Terraform-only run (see InfrastructureFixture).
@Tag("infra")
@AnalyzeClasses(packages = "edu.lyra.members.api", importOptions = ImportOption.DoNotIncludeTests.class)
class SecurityRulesTest {

    private static final Set<String> ADMIN_ONLY = AccessModel.load().adminOnly();

    private static final DescribedPredicate<CanBeAnnotated> IS_HTTP_MAPPED =
            annotatedWith(GetMapping.class).or(annotatedWith(PostMapping.class)).or(annotatedWith(PutMapping.class))
                                           .or(annotatedWith(PatchMapping.class))
                                           .or(annotatedWith(DeleteMapping.class));
            //@formatter:on

    /**
     * Every use case that changes something decides who may run it: it asks a {@code *Policy}, or it binds the change
     * to the caller's own identity. Without this a new write is open to anyone holding the scope.
     *
     * <p>Compliant: {@code SchoolService.create} calls {@code SchoolPolicy.authorizeCreate}
     *
     * <p>Violation: a read-write {@code @Transactional} method of a service that saves without asking anyone
     */
    @ArchTest
    static final ArchRule everyWriteUseCaseAuthorizesTheCaller =
            //@formatter:off
            methods().that().areDeclaredInClassesThat().haveSimpleNameEndingWith("Service")
                     .and(describe("change something", SecurityRulesTest::isAWriteUseCase))
                     .should(new ArchCondition<>("ask a policy, or bind the change to the caller") {
                         @Override
                         public void check(final JavaMethod method, final ConditionEvents events) {
                             final boolean authorizes = callsReachableFrom(method).anyMatch(
                                     call -> isAPolicy(call.getTargetOwner()) ||
                                             isPrincipal(call) && "requireCurrentId".equals(call.getName()));
                             events.add(new SimpleConditionEvent(method, authorizes,
                                     "%s authorizes nothing".formatted(method.getFullName())));
                         }
                     });
    //@formatter:on

    /**
     * An endpoint requires a permission only administrators hold (see {@code infra/auth0/access-model.yaml}) exactly
     * when its use case is for admins only. The identity provider refuses everyone else at the door; the policy
     * enforces the rule for every protocol, not just this one.
     *
     * <p>Compliant: {@code POST /schools} requires {@code schools.create}, which only {@code admin} holds, and
     * {@code SchoolPolicy.authorizeCreate} asks for an admin
     *
     * <p>Violation: either of the two without the other
     */
    @ArchTest
    static final ArchRule adminOnlyEndpointsAndUseCasesAgree =
            //@formatter:off
            methods().that(IS_HTTP_MAPPED).and().areDeclaredInClassesThat().resideInAPackage("..rest")
                     .and().areDeclaredInClassesThat().haveSimpleNameEndingWith("Controller")
                     .should(new ArchCondition<>("require an admin permission if and only if only an admin may pass") {
                         @Override
                         public void check(final JavaMethod endpoint, final ConditionEvents events) {
                             final boolean declared = scopesOf(endpoint).stream().anyMatch(ADMIN_ONLY::contains);
                             final boolean enforced = isAdminOnly(endpoint);
                             events.add(new SimpleConditionEvent(endpoint, declared == enforced,
                                     "%s requires an admin permission: %s, but its policy is for admins only: %s"
                                             .formatted(endpoint.getFullName(), declared, enforced)));
                         }
                     });

    private static List<String> scopesOf(final JavaMethod endpoint) {
        return List.of(endpoint.getAnnotationOfType(SecurityRequirement.class).scopes());
    }

    private static boolean isAWriteUseCase(final JavaMethod method) {
        return method.isAnnotatedWith(Transactional.class) &&
               ! method.getAnnotationOfType(Transactional.class).readOnly();
    }

    private static boolean isAdminOnly(final JavaMethod endpoint) {
        final List<JavaMethod> checks = endpoint.getMethodCallsFromSelf().stream()
                .filter(call -> call.getTargetOwner().getSimpleName().endsWith("Service"))
                .flatMap(call -> call.getTarget().resolveMember().stream())
                .flatMap(SecurityRulesTest::callsReachableFrom)
                .filter(call -> isAPolicy(call.getTargetOwner()))
                .flatMap(call -> call.getTarget().resolveMember().stream())
                .toList();
        return ! checks.isEmpty() && checks.stream().allMatch(
                check -> callsReachableFrom(check, true).filter(SecurityRulesTest::isPrincipal)
                                                        .map(JavaMethodCall::getName).collect(Collectors.toSet())
                                                        .equals(Set.of("isAdmin")));
    }

    private static boolean isAPolicy(final JavaClass javaClass) {
        return javaClass.getSimpleName().endsWith("Policy");
    }

    private static boolean isHelperOf(final JavaMethod start, final JavaClass target) {
    return target.getPackageName().equals(start.getOwner().getPackageName()) &&
           ! target.getSimpleName().endsWith("Service");
}

private static boolean isPrincipal(final JavaMethodCall call) {
        return call.getTargetOwner().isEquivalentTo(AuthenticatedPrincipal.class);
    }

    // The calls a method makes, itself or through the other methods of its own class.
    private static Stream<JavaMethodCall> callsReachableFrom(final JavaMethod start) {
        return callsReachableFrom(start, false);
    }

    // The same, also through the helpers a policy keeps in its own package, such as the roles it asks about.
    private static Stream<JavaMethodCall> callsReachableFrom(final JavaMethod start, final boolean withHelpers) {
        final Set<JavaMethod>   reached = new LinkedHashSet<>();
        final Deque<JavaMethod> pending = new ArrayDeque<>(List.of(start));
        while(! pending.isEmpty()) {
            final JavaMethod method = pending.pop();
            if(reached.add(method)) {
                method.getMethodCallsFromSelf().stream()
                      .filter(call -> call.getTargetOwner().equals(start.getOwner()) ||
                                      withHelpers && isHelperOf(start, call.getTargetOwner()))
                      .forEach(call -> call.getTarget().resolveMember().ifPresent(pending::push));
            }
        }
        return reached.stream().flatMap(method -> method.getMethodCallsFromSelf().stream());
    }

}
