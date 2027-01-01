package edu.lyra.members.api;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.yaml.snakeyaml.Yaml;

/**
 * A workflow of GitHub Actions, read as YAML: its text says nothing certain about which job a line belongs to.
 *
 * @param name   the name of its file
 * @param common what it sets outside its jobs
 * @param jobs   its jobs, by name
 */
record Workflow(
        String name,
        Map<Object, Object> common,
        Map<String, Map<String, Object>> jobs
) {

    private static final Path WORKFLOWS = Path.of(".github", "workflows");

    static List<Workflow> all() {
        try(Stream<Path> files = Files.list(WORKFLOWS)) {
            return files.map(file -> named(file.getFileName().toString())).toList();
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static Workflow named(final String name) {
        final String text = InfrastructureFixture.read(WORKFLOWS.resolve(name).toString());
        final Map<Object, Object> content = new Yaml().load(text);
        @SuppressWarnings("unchecked")
        final Map<String, Map<String, Object>> jobs = (Map<String, Map<String, Object>>) content.remove("jobs");
        return new Workflow(name, content, jobs);
    }

    /** The events that start it, by name. YAML reads the key "on" as true. */
    @SuppressWarnings("unchecked")
    Map<String, Object> triggers() {
        return (Map<String, Object>) this.common.get(true);
    }

    /** The jobs that mention something, as "file: job", with the environment of each, or "" for one that has none. */
    Map<String, String> environmentsOfTheJobsWith(final String text) {
        return this.jobs.entrySet().stream()
                        .filter(job -> job.getValue().toString().contains(text))
                        .collect(Collectors.toMap(job -> this.name + ": " + job.getKey(),
                                                  job -> environmentOf(job.getValue())));
    }

    // A job says its name alone, or among the settings of the environment ("deployment: false").
    private static String environmentOf(final Map<String, Object> job) {
        final Object environment = job.getOrDefault("environment", "");
        return String.valueOf(environment instanceof final Map<?, ?> settings ? settings.get("name") : environment);
    }

}
