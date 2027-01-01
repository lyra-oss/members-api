package edu.lyra.members.api.schema;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import edu.lyra.members.api.environment.DatabaseMigrator;
import lombok.experimental.UtilityClass;

/**
 * The names of the migrations, in the order an empty database gets them.
 */
@UtilityClass
class MigrationFiles {

    static List<String> names() {
        try(Stream<Path> files = Files.list(Path.of(DatabaseMigrator.LOCATION.replace("filesystem:", "")))) {
            return files.map(file -> file.getFileName().toString())
                        .sorted(Comparator.comparingLong(name -> Long.parseLong(version(name)))).toList();
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * @return what is between the {@code V} and the {@code __} of its name
     */
    static String version(final String name) {
        return name.substring(1, name.indexOf("__"));
    }

}
