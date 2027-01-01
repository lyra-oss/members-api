package edu.lyra.members.api.architecture;

import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import edu.lyra.members.api.config.cache.CachedQuery;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import org.hibernate.annotations.Cache;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import static com.tngtech.archunit.base.DescribedPredicate.describe;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;

/** What is read is cached: without these, a new collection or query quietly goes to the database every time. */
@AnalyzeClasses(packages = "edu.lyra.members.api", importOptions = ImportOption.DoNotIncludeTests.class)
class CacheRulesTest {

    /** sharedCache.mode caches the entities, but no collection without its own annotation. */
    @ArchTest
    static final ArchRule collectionsAreCached =
            fields().that().areAnnotatedWith(ElementCollection.class)
                    .or().areAnnotatedWith(OneToMany.class)
                    .or().areAnnotatedWith(ManyToMany.class)
                    .should().beAnnotatedWith(Cache.class)
                    .allowEmptyShould(true);

    /** A query that locks or writes is the exception: it has to reach the database. */
    @ArchTest
    static final ArchRule repositoryQueriesAreCached =
            methods().that().areDeclaredInClassesThat().areAssignableTo(Repository.class)
                     .and().areNotAnnotatedWith(Lock.class)
                     .and().areNotAnnotatedWith(Modifying.class)
                     .and(describe("run a query of their own", method -> ! isDefault(method)))
                     .should().beAnnotatedWith(CachedQuery.class);

    /** Spring Data counts a derived query's pages in a way that skips the cache. */
    @ArchTest
    static final ArchRule pagedQueriesDeclareTheirCount =
            methods().that().areDeclaredInClassesThat().areAssignableTo(Repository.class)
                     .and().haveRawReturnType(Page.class)
                     .and(describe("run a query of their own", method -> ! isDefault(method)))
                     .should(new ArchCondition<>("declare a count query, or be findAll") {
                         @Override
                         public void check(final JavaMethod method, final ConditionEvents events) {
                             final boolean counted =
                                     "findAll".equals(method.getName()) ||
                                     method.tryGetAnnotationOfType(Query.class)
                                           .map(query -> ! query.countQuery().isEmpty()).orElse(false);
                             if(! counted) {
                                 events.add(SimpleConditionEvent.violated(
                                         method, method.getFullName() + " pages without a @Query countQuery"));
                             }
                         }
                     });

    // A default method only puts together what other methods of the repository ask.
    private static boolean isDefault(final JavaMethod method) {
        return ! method.getModifiers().contains(JavaModifier.ABSTRACT);
    }

}
