package edu.lyra.members.api.schema;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * What a database holds that a migration or Hibernate shapes: every column, constraint, index and sequence of the
 * public schema, one per line and sorted, so that the order in which columns were added does not count. Flyway's own
 * history table is not part of the model.
 */
final class SchemaDescription {

    private static final String QUERY = """
            select 'column ' || table_name || '.' || column_name || ' ' || data_type
                   || coalesce('(' || character_maximum_length || ')', '')
                   || case when is_nullable = 'NO' then ' not null' else '' end
                   || coalesce(' default ' || column_default, '')
              from information_schema.columns
             where table_schema = 'public' and table_name <> 'flyway_schema_history'
            union all
            select 'constraint ' || c.relname || '.' || k.conname || ' ' || pg_get_constraintdef(k.oid)
              from pg_constraint k join pg_class c on c.oid = k.conrelid
             where k.connamespace = 'public'::regnamespace and c.relname <> 'flyway_schema_history'
            union all
            select 'index ' || indexdef
              from pg_indexes
             where schemaname = 'public' and tablename <> 'flyway_schema_history'
            union all
            select 'sequence ' || sequencename || ' ' || data_type || ' by ' || increment_by
              from pg_sequences
             where schemaname = 'public'
            order by 1
            """;

    private SchemaDescription() {
    }

    static List<String> of(final String url) {
        final List<String> lines = new ArrayList<>();
        try(var connection = SchemaDatabases.connect(url);
            var statement = connection.createStatement();
            ResultSet rows = statement.executeQuery(QUERY)) {
            while(rows.next()) {
                lines.add(rows.getString(1));
            }
        } catch(final SQLException e) {
            throw new IllegalStateException(e);
        }
        return lines;
    }

    static String differences(final List<String> expected, final List<String> actual) {
        final List<String> missing = expected.stream().filter(line -> ! actual.contains(line)).toList();
        final List<String> extra   = actual.stream().filter(line -> ! expected.contains(line)).toList();
        return missing.isEmpty() && extra.isEmpty() ? "" : """
                Missing:
                  %s
                Extra:
                  %s
                """.formatted(String.join("\n  ", missing), String.join("\n  ", extra));
    }

}
