package edu.lyra.members.api.architecture;

import java.lang.annotation.Annotation;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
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
import edu.lyra.members.api.config.security.AuthenticatedPrincipal;
import io.swagger.v3.oas.annotations.security.OAuthScope;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.function.ThrowingSupplier;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;

import static com.tngtech.archunit.base.DescribedPredicate.describe;
import static com.tngtech.archunit.core.domain.properties.CanBeAnnotated.Predicates.annotatedWith;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods;

@AnalyzeClasses(packages = "edu.lyra.members.api", importOptions = ImportOption.DoNotIncludeTests.class)
class SecurityRulesTest {

    private static final String SECURITY_PACKAGE = "..config.security..";

    private static final String ADMIN_SCOPE = "role:admin";

    private static final Map<Class<? extends Annotation>, Set<String>> ACTIONS =
            Map.of(GetMapping.class, Set.of("read"), PostMapping.class, Set.of("create"),
                   PutMapping.class, Set.of("create", "update"), PatchMapping.class, Set.of("update"),
                   DeleteMapping.class, Set.of("update", "delete"));

    private static final DescribedPredicate<CanBeAnnotated> IS_HTTP_MAPPED =
            annotatedWith(GetMapping.class).or(annotatedWith(PostMapping.class)).or(annotatedWith(PutMapping.class))
                                           .or(annotatedWith(PatchMapping.class))
                                           .or(annotatedWith(DeleteMapping.class));

    /**
     * Only classes inside "config.security" may depend on Spring Security's SecurityContextHolder; everywhere else must
     * obtain the current user via AuthenticatedPrincipal instead, keeping security-context access centralized.
     *
     * <p>Compliant: {@code SecurityContextHolder} used from
     * {@code edu.lyra.members.api.config.security.JwtAuthenticatedPrincipalResolver}
     *
     * <p>Violation: {@code SecurityContextHolder} used from
     * {@code edu.lyra.members.api.adult.rest.AdultController}
     */
    @ArchTest
    static final ArchRule securityContextIsAccessedOnlyInTheSecurityPackage =
            //@formatter:off
            noClasses().that().resideOutsideOfPackage(SECURITY_PACKAGE)
                       .should().dependOnClassesThat()
                       .haveFullyQualifiedName("org.springframework.security.core.context.SecurityContextHolder")
                       .as("only 'config.security' may touch SecurityContextHolder; "
                           + "everything else should use AuthenticatedPrincipal");
            //@formatter:on

    /**
     * Only classes inside "config.security" may depend on JwtAuthenticationToken; everywhere else must use
     * AuthenticatedPrincipal instead of unwrapping JWTs directly.
     *
     * <p>Compliant: {@code JwtAuthenticationToken} used from
     * {@code edu.lyra.members.api.config.security.JwtAuthenticatedPrincipalResolver}
     *
     * <p>Violation: {@code JwtAuthenticationToken} used from
     * {@code edu.lyra.members.api.adult.rest.AdultController}
     */
    @ArchTest
    static final ArchRule jwtAuthenticationIsUnwrappedOnlyInTheSecurityPackage =
            //@formatter:off
            noClasses().that().resideOutsideOfPackage(SECURITY_PACKAGE)
                       .should().dependOnClassesThat()
                       .haveFullyQualifiedName(
                               "org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken")
                       .as("only 'config.security' may unwrap JwtAuthenticationToken; "
                           + "everything else should use AuthenticatedPrincipal");
            //@formatter:on

    /**
     * No method may be annotated with {@code @PreAuthorize}: every access decision is made centrally, before Spring
     * MVC dispatches the request, by {@code SecurityRequirementAuthorizationManager} reading the target method's
     * {@code @SecurityRequirement} — never inside the controller method itself.
     *
     * <p>{@code @PreAuthorize} runs only after the request body has already been bound and validated, so a caller
     * lacking permission would learn validation details (via a 400) before learning they are unauthorized; the
     * centralized check runs first and always answers with 403 (or 401), closing that gap.
     *
     * <p>Compliant: an access rule expressed as
     * {@code @SecurityRequirement(name = "oauth2", scopes = {"parents.create", "role:admin"})} on
     * {@code edu.lyra.members.api.adult.rest.AdultController#grantParentRole}
     *
     * <p>Violation: {@code @PreAuthorize("hasRole('admin')")} on any method
     */
    @ArchTest
    static final ArchRule noMethodIsAnnotatedWithPreAuthorize =
            noMethods().should().beAnnotatedWith(PreAuthorize.class)
                       .as("access is granted centrally by SecurityRequirementAuthorizationManager reading "
                           + "@SecurityRequirement; @PreAuthorize would run after request-body validation and could "
                           + "leak validation errors to a caller who isn't even authorized to see them");

    /**
     * Every HTTP-mapped method in a "..rest" package must carry {@code @SecurityRequirement}, so a new endpoint can
     * never go live without an explicit, reviewable access decision.
     *
     * <p>Compliant: {@code @SecurityRequirement(name = "oauth2", scopes = "kids.read")} on
     * {@code edu.lyra.members.api.kid.rest.KidController#findAll}
     *
     * <p>Violation: a {@code @GetMapping}-annotated method in a "..rest" package with no {@code @SecurityRequirement}
     */
    @ArchTest
    static final ArchRule everyHttpMappedRestMethodDeclaresSecurityRequirement =
            //@formatter:off
            methods().that(IS_HTTP_MAPPED).and().areDeclaredInClassesThat().resideInAPackage("..rest")
                     .should().beAnnotatedWith(SecurityRequirement.class)
                     .as("every HTTP-mapped '..rest' method must declare @SecurityRequirement, "
                         + "so it is never reachable without an explicit access decision");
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
     * An endpoint declares {@code role:admin} exactly when its use case is for admins only. The declaration documents
     * the rule in the OpenAPI description; the policy enforces it for every protocol, not just this one.
     *
     * <p>Compliant: {@code POST /schools} declares {@code role:admin} and {@code SchoolPolicy.authorizeCreate} asks
     * for an admin
     *
     * <p>Violation: either of the two without the other
     */
    @ArchTest
    static final ArchRule adminOnlyEndpointsAndUseCasesAgree =
            //@formatter:off
            methods().that(IS_HTTP_MAPPED).and().areDeclaredInClassesThat().resideInAPackage("..rest")
                     .and().areDeclaredInClassesThat().haveSimpleNameEndingWith("Controller")
                     .should(new ArchCondition<>("declare role:admin if and only if only an admin passes the policy") {
                         @Override
                         public void check(final JavaMethod endpoint, final ConditionEvents events) {
                             final boolean declared = scopesOf(endpoint).contains(ADMIN_SCOPE);
                             final boolean enforced = isAdminOnly(endpoint);
                             events.add(new SimpleConditionEvent(endpoint, declared == enforced,
                                     "%s declares role:admin: %s, but its policy is for admins only: %s"
                                             .formatted(endpoint.getFullName(), declared, enforced)));
                         }
                     });
    //@formatter:on

    /**
     * A scope's action matches what the HTTP method does, so a token meant for creating cannot delete.
     *
     * <p>Compliant: {@code DELETE /adults/{id}/parent} requires {@code parents.delete}
     *
     * <p>Violation: a {@code DELETE} endpoint requiring {@code parents.create}
     */
    @ArchTest
    static final ArchRule scopesMatchTheHttpMethod =
            //@formatter:off
            methods().that(IS_HTTP_MAPPED).and().areDeclaredInClassesThat().resideInAPackage("..rest")
                     .should(new ArchCondition<>("require scopes whose action fits the HTTP method") {
                         @Override
                         public void check(final JavaMethod endpoint, final ConditionEvents events) {
                             final Set<String> allowed = ACTIONS.entrySet().stream()
                                     .filter(entry -> endpoint.isAnnotatedWith(entry.getKey()))
                                     .flatMap(entry -> entry.getValue().stream()).collect(Collectors.toSet());
                             scopesOf(endpoint).stream().filter(scope -> ! ADMIN_SCOPE.equals(scope)).forEach(
                                     scope -> events.add(new SimpleConditionEvent(endpoint,
                                             allowed.contains(scope.substring(scope.lastIndexOf('.') + 1)),
                                             "%s requires %s".formatted(endpoint.getFullName(), scope))));
                         }
                     });
    //@formatter:on

    /**
     * Every scope an endpoint requires is one the security scheme declares: a misspelt one could never be granted,
     * locking everybody out of the endpoint.
     *
     * <p>Compliant: {@code kids.read}
     *
     * <p>Violation: {@code kid.read}
     */
    @ArchTest
    static final ArchRule endpointsRequireOnlyDeclaredScopes =
            //@formatter:off
            methods().that(IS_HTTP_MAPPED).and().areDeclaredInClassesThat().resideInAPackage("..rest")
                     .should(new ArchCondition<>("require only scopes the security scheme declares") {
                         @Override
                         public void check(final JavaMethod endpoint, final ConditionEvents events) {
                             final Set<String> declared = declaredScopes();
                             scopesOf(endpoint).forEach(scope -> events.add(new SimpleConditionEvent(endpoint,
                                     declared.contains(scope),
                                     "%s requires the undeclared %s".formatted(endpoint.getFullName(), scope))));
                         }
                     });
    //@formatter:on

    private static Set<String> declaredScopes() {
        final SecurityScheme scheme = ThrowingSupplier.of(
                () -> Class.forName("edu.lyra.members.api.config.web.OpenApiSecurityConfiguration")).get()
                .getAnnotation(SecurityScheme.class);
        return Arrays.stream(scheme.flows().password().scopes()).map(OAuthScope::name).collect(Collectors.toSet());
    }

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
