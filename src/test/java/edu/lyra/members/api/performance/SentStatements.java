package edu.lyra.members.api.performance;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.boot.test.context.TestComponent;

/** Keeps the SQL that Hibernate sends. */
@TestComponent
class SentStatements
        implements StatementInspector, HibernatePropertiesCustomizer {

    private final transient List<String> statements = new ArrayList<>();

    @Override
    public void customize(final Map<String, Object> properties) {
        properties.put("hibernate.session_factory.statement_inspector", this);
    }

    @Override
    public String inspect(final String sql) {
        this.statements.add(sql);
        return sql;
    }

    void clear() {
        this.statements.clear();
    }

    List<String> all() {
        return List.copyOf(this.statements);
    }

}
