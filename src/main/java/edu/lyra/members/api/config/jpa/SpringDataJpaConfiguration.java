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
// The native image can't see what only the deployment names (infra/aws/modules): the dialect of the database, its
// driver, which reads its settings by reflection, and the URL's certificate check. Nor what only an annotation does.
@RegisterReflection(classes = { SingleCertValidatingFactory.class, OutermostTransaction.class },
                    classNames = { "software.amazon.dsql.hibernate.dialect.AuroraDSQLDialect",
                                   "software.amazon.dsql.jdbc.DSQLConnector",
                                   "software.amazon.dsql.jdbc.PropertyDefinition" },
                    memberCategories = { MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                                         MemberCategory.ACCESS_DECLARED_FIELDS })
class SpringDataJpaConfiguration {}
