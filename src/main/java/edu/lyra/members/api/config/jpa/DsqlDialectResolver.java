package edu.lyra.members.api.config.jpa;

import org.hibernate.dialect.Dialect;
import org.hibernate.engine.jdbc.dialect.spi.DialectResolutionInfo;
import org.hibernate.engine.jdbc.dialect.spi.DialectResolver;
import org.jspecify.annotations.Nullable;

/**
 * Picks {@link DsqlDialect} for PostgreSQL, which is also what Aurora DSQL says that it is. Any other database keeps
 * what Hibernate picks for it, such as H2 in the tests that need no PostgreSQL. {@code application.properties} names
 * this class.
 *
 * @author Esteban Cristóbal Rodríguez
 */
public class DsqlDialectResolver
        implements DialectResolver {

    @Override
    public @Nullable Dialect resolveDialect(final DialectResolutionInfo info) {
        return "PostgreSQL".equals(info.getDatabaseName()) ? new DsqlDialect(info) : null;
    }

}
