package edu.lyra.members.api.adult.application;

import java.util.UUID;

import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.config.jpa.ListOrder;
import edu.lyra.members.api.exceptions.InvalidListRequestException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.context.SecurityContextHolder;

import static edu.lyra.members.api.config.security.Permission.TEACHERS_READ;
import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;
import static edu.lyra.members.api.config.security.TestAuthentication.authenticateWithoutAPerson;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TeacherMailVisibilityTest {

    private static final AdultView TEACHER =
            new AdultView(UUID.randomUUID(), "Marta", "Ibáñez", "marta.ibanez@example.com");
    private static final Pageable  BY_MAIL = PageRequest.of(0, 20, Sort.by("mail"));

    @Mock
    private AdultViewRepository views;

    @InjectMocks
    private TeacherMailVisibility visibility;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void anAdminSeesTheMailWithoutBeingATeacher() {
        authenticateAs(UUID.randomUUID(), "admin");

        assertTrue(this.visibility.showsMail());
        assertEquals(TEACHER, this.visibility.shown(TEACHER));
        verifyNoInteractions(this.views);
    }

    @Test
    void aTeacherSeesTheMail() {
        final UUID id = UUID.randomUUID();
        authenticateAs(id);
        when(this.views.existsByIdAndTeacherTrue(id)).thenReturn(true);

        assertTrue(this.visibility.showsMail());
        assertEquals(TEACHER, this.visibility.shown(TEACHER));
    }

    @Test
    void anyoneElseSeesTheNamesAlone() {
        authenticateAs(UUID.randomUUID());

        assertFalse(this.visibility.showsMail());
        assertEquals(new AdultView(TEACHER.id(), "Marta", "Ibáñez", null), this.visibility.shown(TEACHER));
    }

    @Test
    void anApplicationIsNobodyWhoSeesTheMail() {
        authenticateWithoutAPerson(TEACHERS_READ);

        assertFalse(this.visibility.showsMail());
        assertNull(this.visibility.shown(TEACHER).mail());
        verifyNoInteractions(this.views);
    }

    @Test
    void onlyWhoSeesTheMailSortsByIt() {
        assertDoesNotThrow(() -> TeacherMailVisibility.order(true).of(BY_MAIL));

        final ListOrder                   order   = TeacherMailVisibility.order(false);
        final InvalidListRequestException refusal =
                assertThrows(InvalidListRequestException.class, () -> order.of(BY_MAIL));

        assertEquals("The list cannot be sorted by mail", refusal.getMessage());
    }

    @Test
    void theNamesSortForEveryone() {
        final Pageable byName = PageRequest.of(0, 20, Sort.by("name"));

        assertEquals(Adult.ORDER.of(byName), TeacherMailVisibility.order(false).of(byName));
    }

}
