package edu.lyra.members.api.architecture;

import java.util.UUID;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import edu.lyra.members.api.config.jpa.Auditable;
import jakarta.persistence.Entity;
import org.springframework.data.repository.Repository;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(packages = "edu.lyra.members.api", importOptions = ImportOption.DoNotIncludeTests.class)
class JpaEntityDependencyRulesTest {

    /**
     * Entities must stay plain domain objects: they may not depend on Spring Data repositories, on "..rest.." classes,
     * on Spring Security, or on Spring HATEOAS, keeping persistence, web and security concerns out of the domain
     * model.
     *
     * <p>Compliant:
     * <pre>{@code
     * @Entity
     * class Member extends Auditable {
     *     private String name; // only depends on JDK/domain types
     * }
     * }</pre>
     *
     * <p>Violation (depends on a repository):
     * <pre>{@code
     * @Entity
     * class Member extends Auditable {
     *     Member(final MemberRepository repository) { ... }
     * }
     * }</pre>
     */
    @ArchTest
    static final ArchRule jpaEntitiesDoNotDependOnInfrastructure =
            //@formatter:off
            noClasses().that().areAnnotatedWith(Entity.class)
                       .should().dependOnClassesThat().areAssignableTo(Repository.class)
                       .orShould().dependOnClassesThat().resideInAnyPackage("..rest..")
                       .orShould().dependOnClassesThat().resideInAPackage("org.springframework.security..")
                       .orShould().dependOnClassesThat().resideInAPackage("org.springframework.hateoas..")
                       .as("JPA entities should stay free of persistence, web and security infrastructure");
            //@formatter:on

    /**
     * No {@code @Entity} may carry a Jackson annotation ({@code com.fasterxml.jackson..} or {@code tools.jackson..});
     * entities are never serialized directly, so wire-format concerns belong on the {@code *Model} that represents them
     * instead.
     *
     * <p>Compliant: {@code @Entity class Member extends Auditable { private String name; }}
     *
     * <p>Violation: {@code @Entity class Member extends Auditable { @JsonIgnore private UUID id; }}
     */
    @ArchTest
    static final ArchRule jpaEntitiesCarryNoJacksonAnnotations =
            //@formatter:off
            noClasses().that().areAnnotatedWith(Entity.class)
                       .should().beAnnotatedWith(DescribedPredicate.describe(
                               "an annotation from com.fasterxml.jackson.. or tools.jackson..",
                               annotation -> annotation.getRawType().getPackageName().startsWith(
                                       "com.fasterxml.jackson") ||
                                             annotation.getRawType().getPackageName().startsWith("tools.jackson")))
                       .as("JPA entities should carry no Jackson annotations; the *Model owns the wire format");
            //@formatter:on

    /**
     * No {@code @Entity} may carry a Bean Validation annotation ({@code jakarta.validation..}); validation happens on
     * the request DTOs at the API boundary instead.
     *
     * <p>Compliant: {@code @Entity class Member extends Auditable { private String name; }}
     *
     * <p>Violation: {@code @Entity class Member extends Auditable { @NotBlank private String name; }}
     */
    @ArchTest
    static final ArchRule jpaEntitiesCarryNoBeanValidationAnnotations =
            //@formatter:off
            noClasses().that().areAnnotatedWith(Entity.class)
                       .should().beAnnotatedWith(DescribedPredicate.describe(
                               "an annotation from jakarta.validation..",
                               annotation -> annotation.getRawType().getPackageName().startsWith(
                                       "jakarta.validation")))
                       .as("JPA entities should carry no Bean Validation annotations; validation lives on request "
                               + "DTOs");

}
