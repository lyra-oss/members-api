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
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * The permissions of {@code security/permissions.json}, generated from the code, and the roles of
 * {@code infra/auth0/access-model.yaml}, which the identity provider is provisioned from, so tests can hold them to
 * each other.
 *
 * @param permissions         every permission, by name, with its description
 * @param roles               the permissions of each role
 * @param consumerPermissions what an application may be granted to call on its own behalf
 */
public record AccessModel(
        Map<String, String> permissions,
        Map<String, Set<String>> roles,
        Set<String> consumerPermissions
) {

    private static final Path PERMISSIONS = Path.of("security", "permissions.json");
    private static final Path ROLES       = Path.of("infra", "auth0", "access-model.yaml");

    public static AccessModel load() {
        try(var reader = Files.newBufferedReader(ROLES)) {
            final Map<String, String> permissions = new JsonMapper().readValue(PERMISSIONS.toFile(),
                                                                               new TypeReference<>() {});
            final Map<String, Map<String, Object>> model = new Yaml().load(reader);
            final Map<String, Set<String>> roles = model.get("roles").entrySet().stream().collect(
                    Collectors.toMap(Map.Entry::getKey, entry -> permissionsOf(entry.getValue())));
            return new AccessModel(permissions, roles, permissionsOf(model.get("consumers")));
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
