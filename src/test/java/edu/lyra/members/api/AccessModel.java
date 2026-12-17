package edu.lyra.members.api;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.yaml.snakeyaml.Yaml;

/**
 * {@code security/access-model.yaml}, the file the identity provider's permissions and roles are provisioned from, so
 * tests can hold the code to it.
 *
 * @param permissions every permission, by name, with its description
 * @param roles       the permissions of each role
 */
public record AccessModel(
        Map<String, String> permissions,
        Map<String, Set<String>> roles
) {

    private static final Path FILE = Path.of("security", "access-model.yaml");

    public static AccessModel load() {
        try(var reader = Files.newBufferedReader(FILE)) {
            final Map<String, Map<String, Object>> model = new Yaml().load(reader);
            final Map<String, String> permissions = model.get("permissions").entrySet().stream().collect(
                    Collectors.toMap(Map.Entry::getKey, entry -> (String) entry.getValue()));
            final Map<String, Set<String>> roles = model.get("roles").entrySet().stream().collect(
                    Collectors.toMap(Map.Entry::getKey,
                                                      entry -> permissionsOf(entry.getValue())));
            return new AccessModel(permissions, roles);
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Set<String> permissionsOf(final Object role) {
        @SuppressWarnings("unchecked")
        final List<String> permissions = (List<String>) ((Map<String, Object>) role).get("permissions");
        return Set.copyOf(permissions);
    }

    /** The permissions that no role but {@code admin} grants. */
    public Set<String> adminOnly() {
        final Set<String> adminOnly = new HashSet<>(this.roles.get("admin"));
        this.roles.entrySet().stream().filter(role -> ! "admin".equals(role.getKey()))
                  .forEach(role -> adminOnly.removeAll(role.getValue()));
        return adminOnly;
    }

}
