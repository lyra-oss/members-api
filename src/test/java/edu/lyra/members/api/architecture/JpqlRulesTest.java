package edu.lyra.members.api.architecture;

import java.util.stream.Stream;

import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import jakarta.persistence.NamedNativeQuery;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.query.BadJpqlGrammarException;
import org.springframework.data.jpa.repository.query.DeclaredQuery;
import org.springframework.data.jpa.repository.query.QueryEnhancerFactories;

import static com.tngtech.archunit.core.domain.JavaCall.Predicates.target;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.belongToAnyOf;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.core.domain.properties.HasName.Predicates.nameStartingWith;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/** The database is asked in the language of JPA: neither in SQL, nor in what only Hibernate understands (HQL). */
@AnalyzeClasses(packages = "edu.lyra.members.api", importOptions = ImportOption.DoNotIncludeTests.class)
class JpqlRulesTest {

    /**
     * Every {@code @Query}, and its count, follows the grammar of JPQL. Hibernate runs its own HQL just as well, so
     * nothing else would tell.
     *
     * <p>Compliant: {@code select c from Classroom c where c.tutorId = :teacherId}
     *
     * <p>Violation: {@code select case when exists (...) then true else false end} (no {@code from}), or a
     * {@code limit}
     */
    @ArchTest
    static final ArchRule queriesAreJpql =
            methods().that().areAnnotatedWith(Query.class).should(new ArchCondition<>("be written in JPQL") {
                @Override
                public void check(final JavaMethod method, final ConditionEvents events) {
                    final Query query = method.getAnnotationOfType(Query.class);
                    if(query.nativeQuery()) {
                        events.add(SimpleConditionEvent.violated(method, method.getFullName() + " is native"));
                    }
                    Stream.of(query.value(), query.countQuery()).filter(text -> ! text.isEmpty()).forEach(text -> {
                        try {
                            QueryEnhancerFactories.jpql().create(DeclaredQuery.jpqlQuery(text));
                        } catch(final BadJpqlGrammarException wrong) {
                            events.add(SimpleConditionEvent.violated(
                                    method, method.getFullName() + ": " + wrong.getMessage()));
                        }
                    });
                }
            });

    /**
     * Forbids SQL by any other way: JDBC, or a native query. The migrations are not classes, and stay in SQL.
     *
     * <p>Violation: a {@code JdbcTemplate}, {@code @NativeQuery} or {@code entityManager.createNativeQuery(...)}
     */
    @ArchTest
    static final ArchRule nothingSpeaksSql =
            noClasses().should().dependOnClassesThat(
                               resideInAnyPackage("java.sql..", "javax.sql..", "org.springframework.jdbc..")
                                       .or(belongToAnyOf(NativeQuery.class, NamedNativeQuery.class)))
                       .orShould().callMethodWhere(target(nameStartingWith("createNative")));

}
