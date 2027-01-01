package edu.lyra.members.api.config.jpa;

import edu.lyra.members.api.MembersApiApplication;
import org.postgresql.ssl.SingleCertValidatingFactory;
import org.springframework.aot.hint.MemberCategory;
import org.springframework.aot.hint.annotation.RegisterReflection;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.ImportRuntimeHints;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@Configuration
@EnableJpaRepositories(basePackageClasses = MembersApiApplication.class)
@EnableTransactionManagement
@ImportRuntimeHints(HibernateRuntimeHints.class)
// Only the URL of a database on AWS names the first one (infra/aws/modules/platform/database.tf), and only
// application.properties the second: the native image can't see either.
@RegisterReflection(classes = { SingleCertValidatingFactory.class, DsqlDialectResolver.class },
                    memberCategories = MemberCategory.INVOKE_PUBLIC_CONSTRUCTORS)
class SpringDataJpaConfiguration {}
