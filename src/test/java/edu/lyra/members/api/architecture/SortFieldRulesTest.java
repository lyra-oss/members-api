package edu.lyra.members.api.architecture;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.config.jpa.ListOrder;
import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.school.domain.Classroom;
import edu.lyra.members.api.school.domain.School;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.util.function.ThrowingSupplier;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

@AnalyzeClasses(packages = "edu.lyra.members.api", importOptions = ImportOption.DoNotIncludeTests.class)
class SortFieldRulesTest {

    // The entity whose query returns each model. A new model belongs here, unless it has no fields.
    private static final Map<String, Class<?>> ENTITIES = Map.of(
            "AdultModel", Adult.class, "ParentModel", Adult.class, "TeacherModel", Adult.class,
            "TeacherSummaryModel", Adult.class, "SchoolModel", School.class, "ClassroomModel", Classroom.class,
            "KidModel", Kid.class);

    private static final DescribedPredicate<JavaClass> SHOW_FIELDS =
            DescribedPredicate.describe("show fields", model -> ! namesOf(model).isEmpty());

    /**
     * A list can be sorted by the fields that its elements show ({@code ListParameters}), and the database sorts it by
     * the field of the entity with that name. The service layer accepts the fields of the entity's order, so the two
     * must be the same: whatever protocol asks, a list is sorted by what it shows.
     *
     * <p>Compliant: {@code KidModel} shows {@code birthdate}, and {@code Kid.ORDER} is sortable by it
     *
     * <p>Violation: {@code KidModel} calls it {@code bornOn}, or {@code Kid.ORDER} is sortable by {@code parentId}
     */
    @ArchTest
    static final ArchRule modelsNameTheirFieldsAsTheEntity =
            classes().that().areAssignableTo(RepresentationModel.class).and(SHOW_FIELDS)
                     .should(new ArchCondition<>("show the fields their entity sorts by") {
                         @Override
                         public void check(final JavaClass model, final ConditionEvents events) {
                             final Class<?> entity = ENTITIES.get(model.getSimpleName());
                             final boolean  same   = entity != null && sortableIn(entity).equals(namesOf(model));
                             events.add(new SimpleConditionEvent(model, same, "%s shows %s, and its entity is %s"
                                     .formatted(model.getSimpleName(), namesOf(model), entity)));
                         }
                     });

    private static Set<String> namesOf(final JavaClass model) {
        return model.getFields().stream().map(JavaField::getName).collect(Collectors.toSet());
    }

    private static Set<String> sortableIn(final Class<?> entity) {
        return ThrowingSupplier.of(() -> (ListOrder) entity.getField("ORDER").get(null)).get().sortableFields();
    }

}
