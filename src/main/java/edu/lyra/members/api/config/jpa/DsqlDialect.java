package edu.lyra.members.api.config.jpa;

import jakarta.persistence.Timeout;
import org.hibernate.engine.jdbc.dialect.spi.DialectResolutionInfo;
import org.hibernate.mapping.ForeignKey;
import org.hibernate.tool.schema.internal.StandardForeignKeyExporter;
import org.hibernate.tool.schema.spi.Exporter;
import software.amazon.dsql.hibernate.dialect.AuroraDSQLDialect;

/**
 * AWS's dialect for Aurora DSQL, which the application also uses on PostgreSQL, so that the tests send what production
 * sends. It changes three things of AWS's:
 * <ul>
 * <li>A read lock is {@code for key share}, where AWS's writes {@code for update}: it still keeps the row from being
 * deleted, and readers don't block each other (DSQL has no {@code for share}). So whatever takes away what another
 * transaction may link to locks the row {@code for update} first.</li>
 * <li>An index is created without {@code async}, which DSQL needs and PostgreSQL doesn't have. Hibernate only creates
 * the schema on PostgreSQL, in tests and locally; on DSQL the migrations do.</li>
 * <li>For the same reason a foreign key is checked as it is added, and is not {@code not valid}.</li>
 * </ul>
 */
class DsqlDialect extends AuroraDSQLDialect {

    private static final String FOR_KEY_SHARE = " for key share";

    private final Exporter<ForeignKey> foreignKeys = new StandardForeignKeyExporter(this);

    DsqlDialect(final DialectResolutionInfo info) {
        super(info);
    }

    @Override
    public String getReadLockString(final Timeout timeout) {
        return FOR_KEY_SHARE;
    }

    @Override
    public String getReadLockString(final int timeout) {
        return FOR_KEY_SHARE;
    }

    @Override
    public String getCreateIndexString(final boolean unique) {
        return unique ? "create unique index" : "create index";
    }

    @Override
    public Exporter<ForeignKey> getForeignKeyExporter() {
        return this.foreignKeys;
    }

}
