package edu.lyra.members.api.person.application;

import java.util.UUID;
import java.util.stream.Stream;

import edu.lyra.members.api.person.Role;
import edu.lyra.members.api.person.domain.Person;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class TeacherPolicyTest {

    @Mock
    private RoleRevocation roleRevocation;

    private TeacherPolicy policy;

    @BeforeEach
    void setUp() {
        this.policy = new TeacherPolicy(this.roleRevocation);
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void allowsAnAdminToUpdateAnyTeacher() {
        authenticateAs(UUID.randomUUID(), "admin");
        assertDoesNotThrow(() -> this.policy.authorizeUpdate(aPerson(UUID.randomUUID())));
    }

    private static void authenticateAs(final UUID id, final String... roles) {
        final Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").subject(id.toString()).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(
                jwt, Stream.of(roles).map(role -> new SimpleGrantedAuthority("ROLE_" + role)).toList()));
    }

    private static Person aPerson(final UUID id) {
        return Person.builder().id(id).build();
    }

    @Test
    void allowsATeacherToUpdateTheirOwnAccount() {
        final UUID id = UUID.randomUUID();
        authenticateAs(id, "teacher");
        assertDoesNotThrow(() -> this.policy.authorizeUpdate(aPerson(id)));
    }

    @Test
    void rejectsATeacherActingOnAnotherTeacher() {
        authenticateAs(UUID.randomUUID(), "teacher");
        final Person teacher = aPerson(UUID.randomUUID());
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(teacher));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(teacher));
        verifyNoInteractions(this.roleRevocation);
    }

    @Test
    void rejectsSomeoneWithTheSameIdButAnotherRole() {
        final UUID id = UUID.randomUUID();
        authenticateAs(id, "parent");
        final Person teacher = aPerson(id);
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(teacher));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(teacher));
    }

    @Test
    void rejectsAnUnauthenticatedCaller() {
        final Person teacher = aPerson(UUID.randomUUID());
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(teacher));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(teacher));
    }

    @Test
    void asksTheGuardsBeforeAllowingADeletion() {
        final UUID id = UUID.randomUUID();
        authenticateAs(id, "teacher");
        this.policy.authorizeDelete(aPerson(id));
        verify(this.roleRevocation).verify(id, Role.TEACHER);
    }

    @Test
    void propagatesTheRefusalOfAGuard() {
        authenticateAs(UUID.randomUUID(), "admin");
        final UUID id = UUID.randomUUID();
        doThrow(new IllegalStateException("still referenced")).when(this.roleRevocation).verify(id, Role.TEACHER);
        final Person teacher = aPerson(id);
        assertThrows(IllegalStateException.class, () -> this.policy.authorizeDelete(teacher));
    }

}
