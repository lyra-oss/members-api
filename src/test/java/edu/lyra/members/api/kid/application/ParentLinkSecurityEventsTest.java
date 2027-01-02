package edu.lyra.members.api.kid.application;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.config.security.RecordedLog;
import edu.lyra.members.api.kid.domain.Kid;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/** {@code PARENT} over a kid is the link between the two. */
@ExtendWith(MockitoExtension.class)
class ParentLinkSecurityEventsTest
        extends KidServiceFixture {

    @RegisterExtension
    final RecordedLog log = RecordedLog.ofSecurityEvents();

    private final UUID former = UUID.randomUUID();
    private final UUID next   = UUID.randomUUID();
    private final Kid  kid    = aKid();

    private UUID kidOfTheFormerParent() {
        this.kid.setParentId(this.former);
        when(this.kidRepository.findById(this.kid.getId())).thenReturn(Optional.of(this.kid));
        return this.kid.getId();
    }

    private String entry(final String event, final UUID parent, final UUID over) {
        return "Security event: %s role=PARENT person=%s over=%s".formatted(event, parent, over);
    }

    private void assertPassed(final UUID id) {
        assertThat(this.log.messages()).hasSize(2);
        assertThat(this.log.messages().getFirst()).startsWith(this.entry("role-removed", this.former, id));
        assertThat(this.log.messages().getLast()).startsWith(this.entry("role-granted", this.next, id));
    }

    @Test
    void aNewKidIsLinkedToWhoRegistersThem() {
        final UUID id = UUID.randomUUID();
        when(this.kidRepository.save(any(Kid.class))).thenAnswer(call -> {
            ReflectionTestUtils.setField(call.getArgument(0, Kid.class), "id", id);
            return call.getArgument(0);
        });

        final UUID parent = this.commands.create(new CreateKidCommand("Alicia", "Gil", LocalDate.of(2019, 1, 1)))
                                         .parentId();

        assertThat(this.log.messages()).singleElement().asString()
                                       .startsWith(this.entry("role-granted", parent, id));
    }

    @Test
    void anUpdateThatChangesTheParentMovesTheLink() {
        final UUID id = this.kidOfTheFormerParent();
        when(this.adultDirectory.lockIfParent(this.next)).thenReturn(true);
        when(this.kidRepository.save(this.kid)).thenReturn(this.kid);

        this.commands.update(id, new UpdateKidCommand(null, null, null, this.next, null));

        this.assertPassed(id);
    }

    @Test
    void aKidBoundToAnotherParentMovesTheLink() {
        final UUID id = this.kidOfTheFormerParent();
        when(this.adultDirectory.lockIfParent(this.next)).thenReturn(true);

        this.associationsCommands.bindParent(this.next, id);

        this.assertPassed(id);
    }

    @Test
    void aKidBoundToTheirOwnParentIsNoChange() {
        final UUID id = this.kidOfTheFormerParent();
        when(this.adultDirectory.lockIfParent(this.former)).thenReturn(true);

        this.associationsCommands.bindParent(this.former, id);

        assertThat(this.log.messages()).isEmpty();
    }

    @Test
    void aDeletedKidIsTheirParentsNoMore() {
        final UUID id = this.kidOfTheFormerParent();

        this.commands.delete(id);

        assertThat(this.log.messages()).hasSize(2);
        assertThat(this.log.messages().getFirst()).startsWith(this.entry("role-removed", this.former, id));
        assertThat(this.log.messages().getLast()).contains("deleted type=KID id=" + id);
    }

}
