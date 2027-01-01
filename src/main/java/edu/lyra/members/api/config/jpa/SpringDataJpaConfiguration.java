package edu.lyra.members.api.config.jpa;

import edu.lyra.members.api.MembersApiApplication;
import org.postgresql.ssl.SingleCertValidatingFactory;
import org.springframework.aot.hint.MemberCategory;
import org.springframework.aot.hint.annotation.RegisterReflection;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.ImportRuntimeHints;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.resilience.annotation.EnableResilientMethods;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@Configuration
@EnableJpaRepositories(basePackageClasses = MembersApiApplication.class)
@EnableTransactionManagement
// For the use cases that RetryOnConflict runs again.
@EnableResilientMethods
@ImportRuntimeHints(HibernateRuntimeHints.class)
// Only the URL of a database on AWS names the first one (infra/aws/modules/platform/database.tf), only
// application.properties the second, and only an annotation the third: the native image can't see any of them.
@RegisterReflection(classes = { SingleCertValidatingFactory.class, DsqlDialectResolver.class,
                                OutermostTransaction.class },
                    memberCategories = MemberCategory.INVOKE_DECLARED_CONSTRUCTORS)
class SpringDataJpaConfiguration {}
