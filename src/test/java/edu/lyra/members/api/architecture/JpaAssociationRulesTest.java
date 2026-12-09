package edu.lyra.members.api.architecture;

import java.util.Set;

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
            //@formatter:on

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
                     .should(new ArchCondition<>("declare every @ManyToOne/@OneToOne as FetchType.LAZY") {

                         @Override
                         public void check(final JavaClass javaClass, final ConditionEvents events) {
                             javaClass.getAllFields().forEach(field -> {
                                 if(field.isAnnotatedWith(ManyToOne.class) &&
                                    field.getAnnotationOfType(ManyToOne.class).fetch() != FetchType.LAZY) {
                                     events.add(violation(javaClass, field));
                                 }
                                 if(field.isAnnotatedWith(OneToOne.class) &&
                                    field.getAnnotationOfType(OneToOne.class).fetch() != FetchType.LAZY) {
                                     events.add(violation(javaClass, field));
                                 }
                             });
                         }

                         private static SimpleConditionEvent violation(
                                 final JavaClass javaClass,
                                 final JavaField field
                         ) {
                             return new SimpleConditionEvent(javaClass, false, EAGER_ASSOCIATION_MESSAGE.formatted(
                                     javaClass.getFullName(), field.getName()));
                         }
                     });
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
                     .should(new ArchCondition<>("never fetch a @OneToMany/@ManyToMany eagerly") {

                         @Override
                         public void check(final JavaClass javaClass, final ConditionEvents events) {
                             javaClass.getAllFields().forEach(field -> {
                                 if(field.isAnnotatedWith(OneToMany.class) &&
                                    field.getAnnotationOfType(OneToMany.class).fetch() != FetchType.LAZY) {
                                     events.add(violation(javaClass, field));
                                 }
                                 if(field.isAnnotatedWith(ManyToMany.class) &&
                                    field.getAnnotationOfType(ManyToMany.class).fetch() != FetchType.LAZY) {
                                     events.add(violation(javaClass, field));
                                 }
                             });
                         }

                         private static SimpleConditionEvent violation(
                                 final JavaClass javaClass,
                                 final JavaField field
                         ) {
                             return new SimpleConditionEvent(javaClass, false, EAGER_ASSOCIATION_MESSAGE.formatted(
                                     javaClass.getFullName(), field.getName()));
                         }
                     });

}
