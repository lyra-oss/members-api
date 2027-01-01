package edu.lyra.members.api.config.jpa;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import javax.sql.DataSource;

import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.config.security.TestJwtDecoderConfiguration;
import edu.lyra.members.api.environment.Sql;
import edu.lyra.members.api.environment.TestEnvironmentConfiguration;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.DockerClientFactory;

import static org.assertj.core.api.Assertions.assertThat;

/** What Hibernate does with {@link DsqlDialect} on a real PostgreSQL. */
@SpringBootTest
@Import({ TestEnvironmentConfiguration.class, TestJwtDecoderConfiguration.class,
        DsqlDialectOnPostgresqlTest.SentSql.class })
@EnabledIf("dockerIsHereOrThisIsCi")
@Tag("spring")
class DsqlDialectOnPostgresqlTest {

    @Autowired private EntityManager       entityManager;
    @Autowired private TransactionTemplate transaction;
    @Autowired private DataSource          dataSource;
    @Autowired private List<String>        sentSql;

    static boolean dockerIsHereOrThisIsCi() {
        return System.getenv("CI") != null || DockerClientFactory.instance().isDockerAvailable();
    }

    @Test
    void isTheDialectInUse() {
        final SessionFactoryImplementor factory =
                this.entityManager.getEntityManagerFactory().unwrap(SessionFactoryImplementor.class);

        assertThat(factory.getJdbcServices().getDialect()).isInstanceOf(DsqlDialect.class);
    }

    @Test
    void locksARowToLinkItForKeyShareAndOneToRemoveItForUpdate() {
        assertThat(this.lockingSql(LockModeType.PESSIMISTIC_READ)).endsWith(" for key share");
        assertThat(this.lockingSql(LockModeType.PESSIMISTIC_WRITE)).endsWith(" for update");
    }

    @Test
    void createsTheForeignKeysCheckedAndTheIndexes() {
        final Sql sql = new Sql(this.dataSource::getConnection);

        assertThat(sql.column("select convalidated from pg_constraint where contype = 'f'")).isNotEmpty()
                                                                                            .containsOnly("t");
        assertThat(sql.column("select indexname from pg_indexes where indexname like 'idx\\_%'")).isNotEmpty();
    }

    private String lockingSql(final LockModeType lock) {
        this.sentSql.clear();
        this.transaction.executeWithoutResult(status -> this.entityManager
                .createQuery("select a from Adult a where a.id = :id", Adult.class)
                .setParameter("id", UUID.randomUUID()).setLockMode(lock).getResultList());
        return this.sentSql.getLast();
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class SentSql {

        private final List<String> statements = new ArrayList<>();

        @Bean
        List<String> sentSql() {
            return this.statements;
        }

        @Bean
        HibernatePropertiesCustomizer keepWhatHibernateSends() {
            final StatementInspector keep = sql -> {
                this.statements.add(sql);
                return sql;
            };
            return properties -> properties.put("hibernate.session_factory.statement_inspector", keep);
        }

    }

}
