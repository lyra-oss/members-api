package edu.lyra.members.api.schema;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import edu.lyra.members.api.environment.Sql;
import lombok.experimental.UtilityClass;

/**
 * Puts one row in every table of a database, built from its catalog: a value of the column's type, and for a foreign
 * key the referenced row's value. A migration that works on an empty table but not on one with rows then fails here.
 */
@UtilityClass
class RowSeeder {

    private static final String COLUMNS = """
            select table_name, column_name, data_type from information_schema.columns
             where table_schema = 'public' and table_name <> 'flyway_schema_history'
             order by table_name, ordinal_position""";

    private static final String REFERENCES = """
            select c.relname, a.attname, r.relname, ra.attname
              from pg_constraint k
              join pg_class c on c.oid = k.conrelid
              join pg_class r on r.oid = k.confrelid
              join pg_attribute a on a.attrelid = k.conrelid and a.attnum = k.conkey[1]
              join pg_attribute ra on ra.attrelid = k.confrelid and ra.attnum = k.confkey[1]
             where k.contype = 'f' and k.connamespace = 'public'::regnamespace""";

    /**
     * @return the tables it filled
     */
    static List<String> seed(final String url) {
        final Sql                         database = SchemaDatabases.sql(url);
        final Map<String, List<String[]>> tables = new LinkedHashMap<>();
        final Map<String, String>         values = new LinkedHashMap<>();
        for(final List<String> column : database.rows(COLUMNS)) {
            tables.computeIfAbsent(column.getFirst(), table -> new ArrayList<>())
                  .add(new String[] {column.get(1), valueOf(column.get(2), column.getFirst())});
        }
        for(final List<String> reference : database.rows(REFERENCES)) {
            values.put(reference.getFirst() + "." + reference.get(1),
                       "(select %s from %s limit 1)".formatted(quote(reference.get(3)), quote(reference.get(2))));
        }
        final List<String> done = new ArrayList<>();
        while(done.size() < tables.size()) {
            final int before = done.size();
            tables.forEach((table, columns) -> {
                if(! done.contains(table) && referencesDone(table, values, done)) {
                    database.execute(insert(table, columns, values));
                    done.add(table);
                }
            });
            if(done.size() == before) {
                throw new IllegalStateException("The foreign keys of " + tables.keySet() + " form a cycle.");
            }
        }
        return done;
    }

    private static boolean referencesDone(final String table, final Map<String, String> values,
                                          final List<String> done) {
        return values.entrySet().stream().filter(reference -> reference.getKey().startsWith(table + "."))
                     .allMatch(reference -> done.stream().anyMatch(reference.getValue()::contains));
    }

    private static String insert(final String table, final List<String[]> columns, final Map<String, String> values) {
        final List<String> names  = columns.stream().map(column -> quote(column[0])).toList();
        final List<String> things = columns.stream().map(column -> values.getOrDefault(table + "." + column[0],
                                                                                         column[1])).toList();
        return "insert into %s (%s) values (%s)".formatted(quote(table), String.join(", ", names),
                                                                           String.join(", ", things));
    }

    /** The catalog's names, quoted as identifiers: they are never taken as SQL. */
    private static String quote(final String identifier) {
        return '"' + identifier.replace("\"", "\"\"") + '"';
    }

    private static String valueOf(final String type, final String table) {
        return switch(type) {
            case "uuid" -> "gen_random_uuid()";
            case "character varying", "text", "character" -> "'x'";
            case "integer", "smallint", "bigint" -> "1";
            case "boolean" -> "false";
            case "date" -> "current_date";
            case "timestamp without time zone", "timestamp with time zone" -> "now()";
            default -> throw new IllegalStateException("RowSeeder has no value for a " + type + " column of " + table);
        };
    }

}
