package edu.lyra.members.api.architecture;

import java.lang.annotation.Annotation;
import java.util.function.Function;
import java.util.function.Predicate;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

@AnalyzeClasses(packages = "edu.lyra.members.api", importOptions = ImportOption.DoNotIncludeTests.class)
class JpaAssociationRulesTest {

    private static final String EAGER_ASSOCIATION_MESSAGE =
            "%s association '%s' is fetched EAGERly; declare fetch = FetchType.LAZY explicitly";

    /**
     * Every singular association ({@code @ManyToOne}, {@code @OneToOne}) must declare {@code fetch = FetchType.LAZY}.
     *
     * <p>JPA defaults these to {@code EAGER}, which is almost never what a paged read path wants: Hibernate walks the
     * whole object graph for every row and the {@code *Model} then discards it. A page of kids over twenty distinct
     * parents cost forty-two statements before these associations were made lazy; it costs two now.
     * {@code FetchPlanTest} pins those numbers, and this rule stops the annotation drifting back.
     *
     * <p>Compliant:
     * <pre>{@code
     * @ManyToOne(fetch = FetchType.LAZY)
     * private Parent parent;
     * }</pre>
     *
     * <p>Violation (defaults to EAGER):
     * <pre>{@code
     * @ManyToOne
     * private Parent parent;
     * }</pre>
     */
    @ArchTest
    static final ArchRule jpaAssociationsAreLazy =
            //@formatter:off
            classes().that().areAnnotatedWith(Entity.class)
                     .should(fetchOnlyWhenAsked("declare every @ManyToOne/@OneToOne as FetchType.LAZY",
                                                field -> eager(field, ManyToOne.class, ManyToOne::fetch) ||
                                                         eager(field, OneToOne.class, OneToOne::fetch)));
    //@formatter:on

    /**
     * No collection association ({@code @OneToMany}, {@code @ManyToMany}) may be fetched eagerly.
     *
     * <p>These default to {@code LAZY}, and an annotation default is indistinguishable from an explicit declaration
     * once compiled, so this rule cannot demand that the fetch type be spelled out. What it does catch is the case that
     * matters: somebody writing {@code FetchType.EAGER} on a collection, which turns every read of the owning entity
     * into an unbounded load of its children.
     *
     * <p>Compliant: {@code @ManyToMany(fetch = FetchType.LAZY) private Set<Teacher> teachers;}
     *
     * <p>Violation: {@code @ManyToMany(fetch = FetchType.EAGER) private Set<Teacher> teachers;}
     */
    @ArchTest
    static final ArchRule jpaCollectionsAreNotEager =
            //@formatter:off
            classes().that().areAnnotatedWith(Entity.class)
                     .should(fetchOnlyWhenAsked("never fetch a @OneToMany/@ManyToMany eagerly",
                                                field -> eager(field, OneToMany.class, OneToMany::fetch) ||
                                                         eager(field, ManyToMany.class, ManyToMany::fetch)));
    //@formatter:on

    private static <A extends Annotation> boolean eager(final JavaField field, final Class<A> association,
                                                        final Function<A, FetchType> fetch) {
        return field.isAnnotatedWith(association) &&
               fetch.apply(field.getAnnotationOfType(association)) != FetchType.LAZY;
    }

    private static ArchCondition<JavaClass> fetchOnlyWhenAsked(final String description,
                                                               final Predicate<JavaField> eager) {
        return new ArchCondition<>(description) {

            @Override
            public void check(final JavaClass javaClass, final ConditionEvents events) {
                javaClass.getAllFields().stream().filter(eager).forEach(field -> events.add(
                        new SimpleConditionEvent(javaClass, false, EAGER_ASSOCIATION_MESSAGE.formatted(
                                javaClass.getFullName(), field.getName()))));
            }
        };
    }

}
