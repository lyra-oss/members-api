package edu.lyra.members.api.architecture;

import java.util.Set;
import java.util.stream.Collectors;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import edu.lyra.members.api.config.jpa.Auditable;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

@AnalyzeClasses(packages = "edu.lyra.members.api", importOptions = ImportOption.DoNotIncludeTests.class)
class JpaEntityRulesTest {

    private static final String HIBERNATE_ENHANCED_FIELD_PREFIX = "$$_hibernate_";

    private static final String MISSING_ENTITY_LISTENERS_MESSAGE =
            "%s is not annotated with @EntityListeners(AuditingEntityListener.class)";

    private static final String MISSING_NO_ARGS_CONSTRUCTOR_MESSAGE =
            "%s does not have a no-args constructor (missing @NoArgsConstructor)";

    private static final String MISSING_LOMBOK_GETTER_MESSAGE =
            "%s does not expose a Lombok-generated getter for field '%s' (missing @Getter)";

    /**
     * Every {@code @Entity} must be annotated with {@code @EntityListeners(AuditingEntityListener.class)}, so JPA
     * auditing (created/modified by and date) is actually wired up rather than silently inert.
     *
     * <p>Compliant:
     * <pre>{@code
     * @Entity
     * @EntityListeners(AuditingEntityListener.class)
     * class Member extends Auditable { ... }
     * }</pre>
     *
     * <p>Violation:
     * <pre>{@code
     * @Entity
     * class Member extends Auditable { ... } // no @EntityListeners
     * }</pre>
     */
    @ArchTest
    static final ArchRule jpaEntitiesAreAnnotatedWithEntityListeners =
            //@formatter:off
            classes().that().areAnnotatedWith(Entity.class)
                     .should(new ArchCondition<>("be annotated with @EntityListeners") {

                         @Override
                         public void check(final JavaClass javaClass, final ConditionEvents events) {
                             final boolean isAnnotated = javaClass.isAnnotatedWith(EntityListeners.class);
                             events.add(new SimpleConditionEvent(javaClass, isAnnotated,
                                                                 MISSING_ENTITY_LISTENERS_MESSAGE.formatted(
                                                                         javaClass.getFullName())));
                         }
                     });
    //@formatter:on

    /**
     * Every {@code @Entity} must rely on Lombok to generate a no-args constructor ({@code @NoArgsConstructor}, which
     * JPA requires) and a getter for every field ({@code @Getter}), instead of hand-written boilerplate that can drift
     * out of sync with the fields.
     *
     * <p>Compliant:
     * <pre>{@code
     * @Entity
     * @Getter
     * @NoArgsConstructor
     * class Member extends Auditable {
     *     private String name;
     * }
     * }</pre>
     *
     * <p>Violation (missing {@code @NoArgsConstructor}):
     * <pre>{@code
     * @Entity
     * @Getter
     * class Member extends Auditable {
     *     private String name;
     *     Member(final String name) { this.name = name; }
     * }
     * }</pre>
     *
     * <p>Violation (missing {@code @Getter}, so field {@code name} has no getter):
     * <pre>{@code
     * @Entity
     * @NoArgsConstructor
     * class Member extends Auditable {
     *     private String name;
     * }
     * }</pre>
     */
    @ArchTest
    static final ArchRule jpaEntitiesUseLombok =
            //@formatter:off
            classes().that().areAnnotatedWith(Entity.class)
                     .should(new ArchCondition<>(
                             "use Lombok to generate a no-args constructor and a getter for every field") {

                         @Override
                         public void check(final JavaClass javaClass, final ConditionEvents events) {
                             final boolean hasNoArgsConstructor = javaClass.getConstructors().stream().anyMatch(
                                     constructor -> constructor.getRawParameterTypes().isEmpty());
                             events.add(new SimpleConditionEvent(javaClass, hasNoArgsConstructor,
                                                                 MISSING_NO_ARGS_CONSTRUCTOR_MESSAGE.formatted(
                                                                         javaClass.getFullName())));
                             final Set<String> methodNames = javaClass.getAllMethods().stream().map(JavaMethod::getName)
                                                                      .collect(Collectors.toSet());
                             // $$_hibernate_* fields are injected by the hibernate-maven-plugin's build-time
                             // bytecode enhancement (see pom.xml) into every entity class for lazy-loading/dirty-
                             // tracking bookkeeping - framework plumbing, not domain data, so exempt from the
                             // getter rule.
                             javaClass.getAllFields().stream()
                                      .filter(field -> ! field.getModifiers().contains(JavaModifier.STATIC))
                                      .filter(field -> ! field.getName().startsWith(HIBERNATE_ENHANCED_FIELD_PREFIX))
                                      .forEach(field -> {
                                          final boolean hasGetter = methodNames.contains(getterNameFor(field));
                                          events.add(new SimpleConditionEvent(javaClass, hasGetter,
                                                                              MISSING_LOMBOK_GETTER_MESSAGE.formatted(
                                                                                      javaClass.getFullName(),
                                                                                      field.getName())));
                                      });
                         }
                     });

    private static String getterNameFor(final JavaField field) {
        final String name   = field.getName();
        final String prefix = field.getRawType().isEquivalentTo(boolean.class) ? "is" : "get";
        return prefix + Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

}
