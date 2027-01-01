package edu.lyra.members.api.environment;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Plain JDBC, for the tests that look at the database behind JPA's back. Each call has a connection of its own.
 *
 * @param connections what opens them
 */
public record Sql(Connections connections) {

    /** Opens a connection that commits each statement by itself. */
    @FunctionalInterface
    public interface Connections {
        Connection open() throws SQLException;
    }

    /** What to do on a connection. */
    @FunctionalInterface
    public interface Work<T> {
        T on(Connection connection) throws SQLException;
    }

    public <T> T with(final Work<T> work) {
        try(Connection connection = this.connections.open()) {
            return work.on(connection);
        } catch(final SQLException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    /** One statement or a script, without parameters. */
    public void execute(final String script) {
        this.with(connection -> {
            try(var statement = connection.createStatement()) {
                return statement.execute(script);
            }
        });
    }

    /** One statement with parameters. */
    public int update(final String sql, final Object... parameters) {
        return this.with(connection -> {
            try(var statement = connection.prepareStatement(sql)) {
                for(int i = 0; i < parameters.length; i++) {
                    statement.setObject(i + 1, parameters[i]);
                }
                return statement.executeUpdate();
            }
        });
    }

    /** Every row of a query, each as its columns in text. */
    public List<List<String>> rows(final String query) {
        return this.with(connection -> {
            try(var statement = connection.createStatement(); ResultSet result = statement.executeQuery(query)) {
                final List<List<String>> rows = new ArrayList<>();
                while(result.next()) {
                    final List<String> row = new ArrayList<>();
                    for(int column = 1; column <= result.getMetaData().getColumnCount(); column++) {
                        row.add(result.getString(column));
                    }
                    rows.add(row);
                }
                return rows;
            }
        });
    }

    /** The first column of every row. */
    public List<String> column(final String query) {
        return this.rows(query).stream().map(List::getFirst).toList();
    }

    /** The only value of a query. */
    public String value(final String query) {
        return this.column(query).getFirst();
    }

}
