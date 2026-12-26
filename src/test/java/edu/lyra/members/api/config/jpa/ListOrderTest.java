package edu.lyra.members.api.config.jpa;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import static org.assertj.core.api.Assertions.assertThat;

class ListOrderTest {

    private final ListOrder order = ListOrder.by("name", "surname");

    @Test
    void aListHasAnOrderOfItsOwn() {
        assertThat(this.order.of(PageRequest.of(3, 20)))
                .isEqualTo(PageRequest.of(3, 20, Sort.by("name", "surname", "id")));
    }

    @Test
    void theOrderThatIsAskedForReplacesItAndIsTotalToo() {
        final Sort asked = Sort.by(Sort.Direction.DESC, "mail");
        assertThat(this.order.of(PageRequest.of(0, 5, asked)))
                .isEqualTo(PageRequest.of(0, 5, asked.and(Sort.by("id"))));
    }

    @Test
    void theIdIsNotAddedAgainWhenALinkToAnotherPageIsFollowed() {
        final Pageable first = this.order.of(PageRequest.of(0, 5));
        assertThat(this.order.of(first.next())).isEqualTo(first.next());
    }

}
