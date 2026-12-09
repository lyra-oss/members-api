package edu.lyra.members.api.architecture;

import java.lang.annotation.Annotation;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.properties.CanBeAnnotated;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import io.swagger.v3.oas.annotations.security.OAuthScope;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.util.function.ThrowingSupplier;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;

import static com.tngtech.archunit.core.domain.properties.CanBeAnnotated.Predicates.annotatedWith;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;

@AnalyzeClasses(packages = "edu.lyra.members.api", importOptions = ImportOption.DoNotIncludeTests.class)
class EndpointScopeRulesTest {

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

}
