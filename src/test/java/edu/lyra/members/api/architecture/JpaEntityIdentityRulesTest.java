package edu.lyra.members.api.architecture;

import java.lang.annotation.Annotation;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import edu.lyra.members.api.config.jpa.Auditable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Version;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

@AnalyzeClasses(packages = "edu.lyra.members.api", importOptions = ImportOption.DoNotIncludeTests.class)
class JpaEntityIdentityRulesTest {

    private static final List<Class<? extends Annotation>> AUDITING_FIELD_ANNOTATIONS =
            List.of(Version.class, CreatedDate.class, CreatedBy.class, LastModifiedDate.class, LastModifiedBy.class);

    private static final List<Class<? extends Annotation>> ID_FIELD_ANNOTATIONS = List.of(Id.class, Column.class);

    private static final String MISSING_AUDITING_FIELD_MESSAGE =
            "%s does not declare an auditing field annotated with @%s";

    private static final String MISSING_ID_FIELD_MESSAGE = "%s does not declare a field annotated with @Id";

    private static final String WRONG_ID_FIELD_TYPE_MESSAGE = "%s id field '%s' is not of type UUID";

    private static final String MISSING_ID_FIELD_ANNOTATION_MESSAGE = "%s id field '%s' is not annotated with @%s";
    //@formatter:on

    /**
     * Every {@code @Entity} must declare all five standard auditing fields — {@code @Version}, {@code @CreatedDate},
     * {@code @CreatedBy}, {@code @LastModifiedDate} and {@code @LastModifiedBy} — so optimistic locking and audit
     * trails behave consistently across every entity.
     *
     * <p>Compliant:
     * <pre>{@code
     * @Entity
     * class Member extends Auditable {
     *     @Version private long version;
     *     @CreatedDate private Instant createdDate;
     *     @CreatedBy private String createdBy;
     *     @LastModifiedDate private Instant lastModifiedDate;
     *     @LastModifiedBy private String lastModifiedBy;
     * }
     * }</pre>
     *
     * <p>Violation ({@code @Version} is missing):
     * <pre>{@code
     * @Entity
     * class Member extends Auditable {
     *     @CreatedDate private Instant createdDate;
     *     @CreatedBy private String createdBy;
     *     @LastModifiedDate private Instant lastModifiedDate;
     *     @LastModifiedBy private String lastModifiedBy;
     * }
     * }</pre>
     */
    @ArchTest
    static final ArchRule jpaEntitiesDeclareAllAuditingFields =
            //@formatter:off
            classes().that().areAnnotatedWith(Entity.class)
                     .should(new ArchCondition<>(
                             "declare version, createdDate, createdBy, lastModifiedDate and updatedBy auditing fields") {

                         @Override
                         public void check(final JavaClass javaClass, final ConditionEvents events) {
                             AUDITING_FIELD_ANNOTATIONS.forEach(annotation -> {
                                 final boolean hasField = javaClass.getAllFields().stream()
                                                                   .anyMatch(field -> field.isAnnotatedWith(annotation));
                                 events.add(new SimpleConditionEvent(javaClass, hasField,
                                                                     MISSING_AUDITING_FIELD_MESSAGE.formatted(
                                                                             javaClass.getFullName(),
                                                                             annotation.getSimpleName())));
                             });
                         }
                     });
    //@formatter:on

    /**
     * Every {@code @Entity} must declare exactly one identifier field of type {@code UUID}, annotated with {@code @Id}
     * and {@code @Column}, keeping primary keys consistent across the domain model. Entities are never serialized
     * directly (every response goes through a {@code *Model}), so there is no {@code @JsonIgnore} requirement here —
     * see {@link #jpaEntitiesCarryNoJacksonAnnotations}.
     *
     * <p>Compliant:
     * <pre>{@code
     * @Entity
     * class Member extends Auditable {
     *     @Id @Column
     *     private UUID id;
     * }
     * }</pre>
     *
     * <p>Violation (wrong type):
     * <pre>{@code
     * @Entity
     * class Member extends Auditable {
     *     @Id @Column
     *     private Long id;
     * }
     * }</pre>
     */
    @ArchTest
    static final ArchRule jpaEntitiesHaveUuidIdField =
            //@formatter:off
            classes().that().areAnnotatedWith(Entity.class)
                     .should(new ArchCondition<>(
                             "declare a UUID id field annotated with @Id and @Column") {

                         @Override
                         public void check(final JavaClass javaClass, final ConditionEvents events) {
                             final Optional<JavaField> idField = javaClass.getAllFields().stream()
                                                                          .filter(field -> field.isAnnotatedWith(
                                                                                  Id.class))
                                                                          .findFirst();
                             if (idField.isEmpty()) {
                                 events.add(new SimpleConditionEvent(javaClass, false,
                                                                     MISSING_ID_FIELD_MESSAGE.formatted(
                                                                             javaClass.getFullName())));
                                 return;
                             }

                             final JavaField field = idField.get();
                             final boolean isUuid = field.getRawType().isEquivalentTo(UUID.class);
                             events.add(new SimpleConditionEvent(javaClass, isUuid,
                                                                 WRONG_ID_FIELD_TYPE_MESSAGE.formatted(
                                                                         javaClass.getFullName(), field.getName())));

                             ID_FIELD_ANNOTATIONS.forEach(annotation -> {
                                 final boolean isAnnotated = field.isAnnotatedWith(annotation);
                                 events.add(new SimpleConditionEvent(javaClass, isAnnotated,
                                                                     MISSING_ID_FIELD_ANNOTATION_MESSAGE.formatted(
                                                                             javaClass.getFullName(), field.getName(),
                                                                             annotation.getSimpleName())));
                             });
                         }
                     });
    //@formatter:on

    /**
     * Every {@code @Entity} must extend the shared {@link Auditable} base class.
     *
     * <p>Compliant: {@code class Member extends Auditable { ... }}
     *
     * <p>Violation: {@code class Member { ... }}
     */
    @ArchTest
    static final ArchRule jpaEntitiesExtendAuditable =
            classes().that().areAnnotatedWith(Entity.class).should().beAssignableTo(Auditable.class);

}
