package edu.lyra.members.api.architecture;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.stream.Stream;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaCall;
import com.tngtech.archunit.core.domain.JavaClass;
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

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaCall.Predicates.target;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.belongToAnyOf;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.core.domain.properties.HasName.Predicates.nameMatching;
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
     * <p>{@code Connection} and {@code SQLException} are what Hibernate asks of a {@code ConnectionProvider}, which
     * only chooses the database a connection goes to (ReplicaConnectionProvider).
     *
     * <p>Violation: a {@code JdbcTemplate}, {@code @NativeQuery} or {@code entityManager.createNativeQuery(...)}
     */
    @ArchTest
    static final ArchRule nothingSpeaksSql =
            noClasses().should().dependOnClassesThat(
                               resideInAnyPackage("java.sql..", "javax.sql..", "org.springframework.jdbc..")
                                       .and(not(belongToAnyOf(Connection.class, SQLException.class)))
                                       .or(belongToAnyOf(NativeQuery.class, NamedNativeQuery.class)))
                       .orShould().callMethodWhere(target(nameStartingWith("createNative")));


    /**
     * Forbids SQL written in a mapping: nothing would check it, and it binds the entity to one database. A
     * {@code @ColumnDefault} stays: it is the literal that a new column needs for a live version to keep inserting.
     *
     * <p>Violation: {@code @Formula("upper(name)")}, {@code @SQLRestriction("deleted = false")} or {@code @Filter}
     */
    @ArchTest
    static final ArchRule mappingsSpeakNoSql =
            noClasses().should().dependOnClassesThat(nameMatching(
                    "org\\.hibernate\\.annotations\\.(\\w*Formula\\w*|SQL\\w+|\\w*Filter\\w*|\\w*Native\\w*|Checks?|" +
                    "Subselect|GeneratedColumn|ColumnTransformers?|DialectOverride)(\\$\\w+)?"));

    /**
     * Every query is the text of a {@code @Query}, where {@link #queriesAreJpql} reads it, or is built with the
     * Criteria API. Hibernate would take HQL from anywhere else.
     *
     * <p>Violation: {@code entityManager.createQuery("from Kid")}, {@code @NamedQuery} or {@code JpaSort.unsafe(...)}
     */
    @ArchTest
    static final ArchRule queriesAreWrittenWhereTheyAreChecked =
            noClasses().should().callMethodWhere(takesTheTextOfAQuery())
                       .orShould().dependOnClassesThat(
                               nameMatching(".*\\.(NamedQuery|NamedQueries|JpaSort)(\\$\\w+)?"));

    private static DescribedPredicate<JavaCall<?>> takesTheTextOfAQuery() {
        return DescribedPredicate.describe("takes the text of a query", call -> {
            final List<JavaClass> parameters = call.getTarget().getRawParameterTypes();
            return call.getTarget().getName().matches("create\\w*Query") && ! parameters.isEmpty() &&
                   parameters.getFirst().isEquivalentTo(String.class);
        });
    }

}
