package edu.lyra.members.api.architecture;

import java.util.stream.Stream;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import edu.lyra.members.api.config.jpa.RetryOnConflict;
import jakarta.persistence.Entity;
import org.springframework.transaction.annotation.Transactional;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

@AnalyzeClasses(packages = "edu.lyra.members.api", importOptions = ImportOption.DoNotIncludeTests.class)
class LayerRulesTest {

    private static final String REST = "REST";

    private static final String APPLICATION = "Application";

    private static final String DOMAIN = "Domain";

    /**
     * The three layers depend in one direction only: "..rest" on "..application", and "..application" on "..domain".
     * The web layer never reaches persistence on its own, and nothing depends on the web layer.
     *
     * <p>Compliant: {@code KidController} calls {@code KidQueryService}, which calls {@code KidRepository}
     *
     * <p>Violation: {@code KidController} reads a {@code Kid}, or {@code KidQueryService} returns a {@code KidModel}
     */
    @ArchTest
    static final ArchRule layersDependDownwardsOnly =
            //@formatter:off
            layeredArchitecture().consideringOnlyDependenciesInLayers()
                    .layer(REST).definedBy("edu.lyra.members.api..rest..")
                    .layer(APPLICATION).definedBy("edu.lyra.members.api..application..")
                    .layer(DOMAIN).definedBy("edu.lyra.members.api..domain..")
                    .whereLayer(REST).mayNotBeAccessedByAnyLayer()
                    .whereLayer(APPLICATION).mayOnlyBeAccessedByLayers(REST)
                    .whereLayer(DOMAIN).mayOnlyBeAccessedByLayers(APPLICATION);
    //@formatter:on

    /**
     * The service layer knows no protocol: no web, HTTP, HATEOAS, servlet or OpenAPI type. This is what lets another
     * protocol, such as gRPC, be added as one more adapter over the same services.
     *
     * <p>Compliant: {@code SchoolQueryService.findAll(Pageable)} returns {@code Page<SchoolView>}
     *
     * <p>Violation: a service returns {@code ResponseEntity} or builds a HATEOAS link
     */
    @ArchTest
    static final ArchRule applicationIsProtocolAgnostic =
            noClasses().that().resideInAPackage("edu.lyra.members.api..application..").should().dependOnClassesThat()
                       .resideInAnyPackage("org.springframework.web..", "org.springframework.http..",
                                           "org.springframework.hateoas..", "org.springframework.data.web..",
                                           "io.swagger..", "jakarta.servlet..");

    /**
     * The service layer reports its own failures, never the persistence ones: a database error's message describes
     * the schema, so the web layer replaces it with a generic one, and a rule's explanation would be lost with it.
     *
     * <p>Compliant: {@code ParentCommandService.register} throws {@code AlreadyRegisteredException}
     *
     * <p>Violation: a service throws {@code DuplicateKeyException}
     */
    @ArchTest
    static final ArchRule applicationReportsItsOwnFailures =
            noClasses().that().resideInAPackage("edu.lyra.members.api..application..").should().dependOnClassesThat()
                       .resideInAPackage("org.springframework.dao..");

    /**
     * No public method of a service may take or return a JPA entity, not even inside a {@code Page} or an
     * {@code Optional}: callers get views and give commands, so the persistence model never crosses the boundary.
     *
     * <p>Compliant: {@code Optional<KidView> findById(UUID id)}
     *
     * <p>Violation: {@code Optional<Kid> findById(UUID id)}
     */
    @ArchTest
    static final ArchRule servicesDoNotExposeEntities =
            //@formatter:off
            classes().that().haveSimpleNameEndingWith("Service")
                     .should(new ArchCondition<>("not take or return entities in their public methods") {

                         @Override
                         public void check(final JavaClass javaClass, final ConditionEvents events) {
                             javaClass.getMethods().stream()
                                      .filter(method -> method.getModifiers().contains(JavaModifier.PUBLIC))
                                      .filter(LayerRulesTest::exposesAnEntity)
                                      .forEach(method -> events.add(new SimpleConditionEvent(method, false,
                                              "%s exposes an entity".formatted(method.getFullName()))));
                         }
                     });
    //@formatter:on

    /**
     * Every service is {@code @Transactional}: a use case is one unit of work, and the views it returns are built while
     * it is still open, so no caller depends on a persistence context outliving the service.
     *
     * <p>Compliant: {@code @Transactional(readOnly = true) public class SchoolQueryService}
     *
     * <p>Violation: a service without {@code @Transactional}
     */
    @ArchTest
    static final ArchRule servicesAreTransactional =
            classes().that().haveSimpleNameEndingWith("Service").and().resideInAPackage("edu.lyra.members.api..application..").should()
                     .beAnnotatedWith(Transactional.class);

    /**
     * Every service carries {@code @RetryOnConflict}: Aurora DSQL refuses at the commit what conflicts with another
     * transaction, and a use case then runs again.
     *
     * <p>Compliant: {@code @Transactional @RetryOnConflict public class KidCommandService}
     *
     * <p>Violation: a {@code @Transactional} service without it
     */
    @ArchTest
    static final ArchRule servicesRunAgainAfterAConflict =
            classes().that().haveSimpleNameEndingWith("Service").and().resideInAPackage("edu.lyra.members.api..application..")
                     .should().beAnnotatedWith(RetryOnConflict.class);

    /**
     * A module's top-level package is its public API, the only part other modules may use. It must stand on its own:
     * no dependency on any layer, so that it can be implemented by a client once the module is a separate service.
     *
     * <p>Compliant: {@code adult.AdultDirectory} uses only {@code adult.AdultSummary} and Spring Data paging
     *
     * <p>Violation: {@code adult.AdultDirectory} returns {@code adult.domain.Adult}
     */
    @ArchTest
    static final ArchRule moduleApisDependOnNoLayer =
            noClasses().that().resideInAnyPackage("edu.lyra.members.api.adult", "edu.lyra.members.api.school",
                                                  "edu.lyra.members.api.kid")
                       .should().dependOnClassesThat().resideInAnyPackage("edu.lyra.members.api..rest..", "edu.lyra.members.api..application..", "edu.lyra.members.api..domain..")
                       .allowEmptyShould(true);

    /**
     * Classes in a "..rest" package are internal wiring, so none of them may be public.
     *
     * <p>Compliant: {@code class AdultController} in {@code adult.rest} (package-private)
     *
     * <p>Violation: {@code public class AdultController} in {@code adult.rest}
     */
    @ArchTest
    static final ArchRule restPackagesContainNoPublicClasses =
            noClasses().that().resideInAnyPackage("..rest").should().bePublic();

    private static boolean exposesAnEntity(final JavaMethod method) {
        return Stream.concat(Stream.of(method.getReturnType()), method.getParameterTypes().stream())
                     .flatMap(type -> type.getAllInvolvedRawTypes().stream())
                     .anyMatch(type -> type.isAnnotatedWith(Entity.class));
    }

}
