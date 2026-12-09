package edu.lyra.members.api.architecture;

import java.lang.annotation.Annotation;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.core.domain.JavaFieldAccess;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

@AnalyzeClasses(packages = "edu.lyra.members.api", importOptions = ImportOption.DoNotIncludeTests.class)
class JpaAssociationMappingRulesTest {

    private static final List<Class<? extends Annotation>> ASSOCIATION_ANNOTATIONS =
            List.of(ManyToOne.class, OneToOne.class, OneToMany.class, ManyToMany.class);

    private static final String ONE_TO_MANY_WITH_JOIN_COLUMN_MESSAGE =
            "%s collection '%s' maps @OneToMany with @JoinColumn; use mappedBy so the column has a single owner";

    private static final String TO_STRING_TOUCHES_ASSOCIATION_MESSAGE =
            "%s toString() reads association '%s'; exclude it (@ToString.Exclude) so printing cannot trigger a lazy " +
            "load";
    //@formatter:on

    /**
     * A {@code @OneToMany} must name its inverse with {@code mappedBy}; it may not carry a {@code @JoinColumn}.
     *
     * <p>A {@code @OneToMany} with {@code @JoinColumn} maps the same foreign-key column as the {@code @ManyToOne} on
     * the other side, with neither side declared the inverse of the other. Writing through the collection then costs an
     * extra UPDATE, leaves the two sides disagreeing in memory, and never assigns the generated id back to the caller's
     * instance. {@code mappedBy} gives the column one owner.
     *
     * <p>Compliant:
     * <pre>{@code
     * @OneToMany(mappedBy = "school", fetch = FetchType.LAZY)
     * private Set<Teacher> teachers;
     * }</pre>
     *
     * <p>Violation:
     * <pre>{@code
     * @OneToMany(fetch = FetchType.LAZY)
     * @JoinColumn(name = "SCHOOL_ID")
     * private Set<Teacher> teachers;
     * }</pre>
     */
    @ArchTest
    static final ArchRule jpaOneToManyCollectionsAreMappedByTheirInverse =
            //@formatter:off
            classes().that().areAnnotatedWith(Entity.class)
                     .should(new ArchCondition<>("map every @OneToMany with mappedBy rather than @JoinColumn") {

                         @Override
                         public void check(final JavaClass javaClass, final ConditionEvents events) {
                             javaClass.getAllFields().stream()
                                      .filter(field -> field.isAnnotatedWith(OneToMany.class))
                                      .filter(field -> field.isAnnotatedWith(JoinColumn.class) ||
                                                       field.getAnnotationOfType(OneToMany.class).mappedBy().isEmpty())
                                      .forEach(field -> events.add(new SimpleConditionEvent(javaClass, false,
                                              ONE_TO_MANY_WITH_JOIN_COLUMN_MESSAGE.formatted(javaClass.getFullName(),
                                                                                             field.getName()))));
                         }
                     });
    //@formatter:on

    /**
     * An entity's {@code toString()} may not read any association field.
     *
     * <p>Now that associations are lazy, printing one either fires an extra query or, on a detached entity, throws
     * {@code LazyInitializationException} - from inside a log statement, where neither belongs. Lombok's
     * {@code @ToString.Exclude} is the fix, but it is {@code RetentionPolicy.SOURCE} and therefore invisible here, so
     * this rule inspects the generated method instead of the annotation. That is the stronger check anyway: it fails on
     * a hand-written {@code toString()} too.
     *
     * <p>Lombok reads fields through their getters, so both a direct field access and a call to an association's
     * getter count as printing it. The check is deliberately a direct one: an accessor that reads an association on the
     * caller's behalf, such as a {@code getSchoolName()} that reads {@code school}, is not traced through.
     *
     * <p>Compliant:
     * <pre>{@code
     * @ToString.Exclude
     * @ManyToOne(fetch = FetchType.LAZY)
     * private Parent parent;
     * }</pre>
     *
     * <p>Violation (no {@code @ToString.Exclude}, so Lombok reads the field):
     * <pre>{@code
     * @ManyToOne(fetch = FetchType.LAZY)
     * private Parent parent;
     * }</pre>
     */
    @ArchTest
    static final ArchRule jpaEntitiesDoNotPrintAssociations =
            //@formatter:off
            classes().that().areAnnotatedWith(Entity.class)
                     .should(new ArchCondition<>("keep association fields out of toString()") {

                         @Override
                         public void check(final JavaClass javaClass, final ConditionEvents events) {
                             final Map<String, String> byGetterName =
                                     javaClass.getAllFields().stream().filter(JpaAssociationMappingRulesTest::isAssociation)
                                              .collect(Collectors.toMap(JpaAssociationMappingRulesTest::getterNameFor,
                                                                        JavaField::getName, (first, _) -> first));
                             javaClass.getMethods().stream()
                                      .filter(method -> "toString".equals(method.getName()))
                                      .filter(method -> method.getRawParameterTypes().isEmpty())
                                      .forEach(method -> {
                                          method.getFieldAccesses().stream()
                                                .map(JavaFieldAccess::getTarget)
                                                .flatMap(target -> target.resolveMember().stream())
                                                .filter(JpaAssociationMappingRulesTest::isAssociation)
                                                .map(JavaField::getName)
                                                .forEach(name -> events.add(violation(javaClass, name)));
                                          method.getMethodCallsFromSelf().stream()
                                                .map(call -> byGetterName.get(call.getTarget().getName()))
                                                .filter(Objects::nonNull)
                                                .forEach(name -> events.add(violation(javaClass, name)));
                                      });
                         }

                         private static SimpleConditionEvent violation(
                                 final JavaClass javaClass,
                                 final String fieldName
                         ) {
                             return new SimpleConditionEvent(javaClass, false,
                                                             TO_STRING_TOUCHES_ASSOCIATION_MESSAGE.formatted(
                                                                     javaClass.getFullName(), fieldName));
                         }
                     });
    //@formatter:on

    private static boolean isAssociation(final JavaField field) {
        return ASSOCIATION_ANNOTATIONS.stream().anyMatch(field::isAnnotatedWith);
    }

    private static String getterNameFor(final JavaField field) {
        final String name   = field.getName();
        final String prefix = field.getRawType().isEquivalentTo(boolean.class) ? "is" : "get";
        return prefix + Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

}
