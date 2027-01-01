package edu.lyra.members.api.config.jpa;

import lombok.experimental.UtilityClass;

/**
 * The Hibernate classes and resources {@link HibernateRuntimeHints} registers for the native image.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@UtilityClass
class HibernateHintTargets {

    // Every org.hibernate.**.*_$logger class present in hibernate-core 7.4.5.Final.
    /** The JBoss Logging implementations Hibernate looks up by name. */
    static final String[] GENERATED_LOGGER_CLASSES =
            { "org.hibernate.action.internal.ActionLogging_$logger", "org.hibernate.boot.BootLogging_$logger",
              "org.hibernate.boot.archive.scan.internal.ScannerLogger_$logger",
              "org.hibernate.boot.beanvalidation.BeanValidationLogger_$logger",
              "org.hibernate.boot.jaxb.JaxbLogger_$logger",
              "org.hibernate.bytecode.enhance.internal.BytecodeEnhancementLogging_$logger",
              "org.hibernate.bytecode.enhance.spi.interceptor.BytecodeInterceptorLogging_$logger",
              "org.hibernate.cache.spi.SecondLevelCacheLogger_$logger",
              "org.hibernate.collection.internal.CollectionLogger_$logger",
              "org.hibernate.context.internal.CurrentSessionLogging_$logger",
              "org.hibernate.dialect.DialectLogging_$logger", "org.hibernate.engine.internal.NaturalIdLogging_$logger",
              "org.hibernate.engine.internal.PersistenceContextLogging_$logger",
              "org.hibernate.engine.internal.SessionMetricsLogger_$logger",
              "org.hibernate.engine.internal.VersionLogger_$logger", "org.hibernate.engine.jdbc.JdbcLogging_$logger",
              "org.hibernate.engine.jdbc.batch.JdbcBatchLogging_$logger",
              "org.hibernate.engine.jdbc.connections.internal.ConnectionProviderLogging_$logger",
              "org.hibernate.engine.jdbc.env.internal.LobCreationLogging_$logger",
              "org.hibernate.engine.jdbc.spi.SQLExceptionLogging_$logger",
              "org.hibernate.event.internal.EntityCopyLogging_$logger",
              "org.hibernate.event.internal.EventListenerLogging_$logger", "org.hibernate.id.UUIDLogger_$logger",
              "org.hibernate.id.enhanced.OptimizerLogger_$logger",
              "org.hibernate.id.enhanced.SequenceGeneratorLogger_$logger",
              "org.hibernate.id.enhanced.TableGeneratorLogger_$logger",
              "org.hibernate.internal.CoreMessageLogger_$logger",
              "org.hibernate.internal.SessionFactoryLogging_$logger",
              "org.hibernate.internal.SessionFactoryRegistryMessageLogger_$logger",
              "org.hibernate.internal.SessionLogging_$logger",
              "org.hibernate.internal.log.ConnectionAccessLogger_$logger",
              "org.hibernate.internal.log.ConnectionInfoLogger_$logger",
              "org.hibernate.internal.log.DeprecationLogger_$logger",
              "org.hibernate.internal.log.IncubationLogger_$logger",
              "org.hibernate.internal.log.StatisticsLogger_$logger",
              "org.hibernate.internal.log.UrlMessageBundle_$logger", "org.hibernate.jpa.internal.JpaLogger_$logger",
              "org.hibernate.loader.ast.internal.MultiKeyLoadLogging_$logger",
              "org.hibernate.metamodel.mapping.MappingModelCreationLogging_$logger",
              "org.hibernate.query.QueryLogging_$logger", "org.hibernate.query.hql.HqlLogging_$logger",
              "org.hibernate.resource.beans.internal.BeansMessageLogger_$logger",
              "org.hibernate.resource.jdbc.internal.LogicalConnectionLogging_$logger",
              "org.hibernate.resource.jdbc.internal.ResourceRegistryLogger_$logger",
              "org.hibernate.resource.transaction.backend.jta.internal.JtaLogging_$logger",
              "org.hibernate.resource.transaction.internal.SynchronizationLogging_$logger",
              "org.hibernate.service.internal.ServiceLogger_$logger",
              "org.hibernate.sql.ast.tree.SqlAstTreeLogger_$logger", "org.hibernate.sql.exec.SqlExecLogger_$logger",
              "org.hibernate.sql.model.ModelMutationLogging_$logger", "org.hibernate.sql.results.LoadingLogger_$logger",
              "org.hibernate.sql.results.ResultsLogger_$logger",
              "org.hibernate.sql.results.graph.embeddable.EmbeddableLoadingLogger_$logger", };

    // Every default-strategy implementation StrategySelectorBuilder hardcodes in hibernate-core 7.4.5.Final.
    private static final String JDBC_BACKEND_PACKAGE = "org.hibernate.resource.transaction.backend.jdbc.internal.";

    /** The strategies Hibernate instantiates by their short name. */
    static final String[] DEFAULT_STRATEGY_CLASSES =
            { JDBC_BACKEND_PACKAGE + "JdbcResourceLocalTransactionCoordinatorBuilderImpl",
              "org.hibernate.resource.transaction.backend.jta.internal.JtaTransactionCoordinatorBuilderImpl",
              "org.hibernate.query.sqm.mutation.internal.cte.CteInsertStrategy",
              "org.hibernate.query.sqm.mutation.internal.temptable.GlobalTemporaryTableInsertStrategy",
              "org.hibernate.query.sqm.mutation.internal.temptable.LocalTemporaryTableInsertStrategy",
              "org.hibernate.query.sqm.mutation.internal.temptable.PersistentTableInsertStrategy",
              "org.hibernate.query.sqm.mutation.internal.cte.CteMutationStrategy",
              "org.hibernate.query.sqm.mutation.internal.temptable.GlobalTemporaryTableMutationStrategy",
              "org.hibernate.query.sqm.mutation.internal.temptable.LocalTemporaryTableMutationStrategy",
              "org.hibernate.query.sqm.mutation.internal.temptable.PersistentTableMutationStrategy",
              "org.hibernate.boot.model.naming.ImplicitNamingStrategyJpaCompliantImpl",
              "org.hibernate.boot.model.naming.ImplicitNamingStrategyLegacyJpaImpl",
              "org.hibernate.boot.model.naming.ImplicitNamingStrategyLegacyHbmImpl",
              "org.hibernate.boot.model.naming.ImplicitNamingStrategyComponentPathImpl",
              "org.hibernate.id.enhanced.StandardNamingStrategy", "org.hibernate.id.enhanced.SingleNamingStrategy",
              "org.hibernate.id.enhanced.LegacyNamingStrategy",
              "org.hibernate.boot.model.relational.ColumnOrderingStrategyStandard",
              "org.hibernate.boot.model.relational.ColumnOrderingStrategyLegacy",
              "org.hibernate.cache.internal.DefaultCacheKeysFactory",
              "org.hibernate.cache.internal.SimpleCacheKeysFactory",
              "org.hibernate.type.format.jakartajson.JsonBJsonFormatMapper",
              "org.hibernate.type.format.jackson.JacksonJsonFormatMapper",
              "org.hibernate.type.format.jackson.Jackson3JsonFormatMapper",
              "org.hibernate.type.format.jackson.JacksonOsonFormatMapper",
              "org.hibernate.type.format.jackson.JacksonXmlFormatMapper",
              "org.hibernate.type.format.jackson.Jackson3XmlFormatMapper",
              "org.hibernate.type.format.jaxb.JaxbXmlFormatMapper", };

    // Every DTD/XSD org.hibernate.boot.jaxb.internal.stax.LocalXmlResourceResolver resolves in hibernate-core
    // 7.4.5.Final, enumerated from the jar's own org/hibernate/**/*.{dtd,xsd} entries.
    /** The schemas Hibernate loads from the classpath while it boots. */
    static final String[] XML_SCHEMA_RESOURCES =
            { "org/hibernate/hibernate-configuration-3.0.dtd", "org/hibernate/hibernate-configuration-4.0.xsd",
              "org/hibernate/hibernate-mapping-3.0.dtd", "org/hibernate/hibernate-mapping-4.0.xsd",
              "org/hibernate/jpa/orm_1_0.xsd", "org/hibernate/jpa/orm_2_0.xsd", "org/hibernate/jpa/orm_2_1.xsd",
              "org/hibernate/jpa/orm_2_2.xsd", "org/hibernate/jpa/orm_3_0.xsd", "org/hibernate/jpa/orm_3_1.xsd",
              "org/hibernate/jpa/orm_3_2.xsd", "org/hibernate/jpa/persistence_1_0.xsd",
              "org/hibernate/jpa/persistence_2_0.xsd", "org/hibernate/jpa/persistence_2_1.xsd",
              "org/hibernate/jpa/persistence_2_2.xsd", "org/hibernate/jpa/persistence_3_0.xsd",
              "org/hibernate/jpa/persistence_3_1.xsd", "org/hibernate/jpa/persistence_3_2.xsd",
              "org/hibernate/xsd/cfg/configuration-3.2.0.xsd", "org/hibernate/xsd/cfg/legacy-configuration-4.0.xsd",
              "org/hibernate/xsd/mapping/legacy-mapping-4.0.xsd", "org/hibernate/xsd/mapping/mapping-3.1.0.xsd",
              "org/hibernate/xsd/mapping/mapping-7.0.xsd", };

}
