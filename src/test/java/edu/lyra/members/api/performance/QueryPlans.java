package edu.lyra.members.api.performance;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.springframework.jdbc.core.JdbcTemplate;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Asks PostgreSQL how it would run a statement, with sequential scans off, so that it reads a whole table only where no
 * index can serve. The connection has to speak the simple protocol ({@code preferQueryMode=simple}).
 */
final class QueryPlans {

    private static final List<String> CONDITIONS = List.of("Filter", "Join Filter", "Hash Cond", "Merge Cond");

    private final JdbcTemplate database;

    QueryPlans(final JdbcTemplate database) {
        this.database = database;
    }

    /**
     * @param sql a statement, with {@code ?} for its parameters
     *
     * @return the steps of its plan that read a whole table or index to find some rows of it: empty if none does
     */
    List<String> readsThatNeedAnIndex(final String sql) {
        final StringBuilder numbered = new StringBuilder();
        int                 count    = 0;
        for(final String part : sql.split("\\?", -1)) {
            numbered.append(count == 0 ? "" : "$" + count).append(part);
            count++;
        }
        final String plan = this.database.execute((java.sql.Connection connection) -> {
            try(var statement = connection.createStatement()) {
                statement.execute("set enable_seqscan = off");
                try(var rows = statement.executeQuery("explain (generic_plan, format json) " + numbered)) {
                    rows.next();
                    return rows.getString(1);
                }
            }
        });
        final List<String> found = new ArrayList<>();
        this.judge(new JsonMapper().readTree(plan).get(0).get("Plan"), found);
        return found;
    }

    /** Whether the step, or one under it, reads all of a table or of an index. */
    private boolean judge(final JsonNode step, final List<String> found) {
        boolean readsAll = "Seq Scan".equals(step.get("Node Type").asString());
        if(step.has("Index Name")) {
            readsAll = ! this.startsWithTheFirstColumn(step);
            // PostgreSQL 18 can search an index by a later column: it then skips through all of it.
            if(readsAll && step.has("Index Cond")) {
                found.add(step.toString());
            }
        }
        for(final JsonNode child : step.path("Plans")) {
            readsAll |= this.judge(child, found);
        }
        if(readsAll && CONDITIONS.stream().anyMatch(step::has)) {
            found.add(step.toString());
        }
        return readsAll;
    }

    private boolean startsWithTheFirstColumn(final JsonNode step) {
        final String column = this.database.queryForObject("""
                select a.attname from pg_index i
                  join pg_attribute a on a.attrelid = i.indrelid and a.attnum = i.indkey[0]
                 where i.indexrelid = '%s'::regclass""".formatted(step.get("Index Name").asString()), String.class);
        return step.has("Index Cond")
               && Pattern.compile("\\(" + column + "\\b").matcher(step.get("Index Cond").asString()).find();
    }

}
