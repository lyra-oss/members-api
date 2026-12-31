package edu.lyra.members.api.config.jpa;

import edu.lyra.members.api.exceptions.InvalidListRequestException;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ListOrderTest {

    private final ListOrder order = ListOrder.by("name", "surname").alsoSortableBy("mail");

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

    @Test
    void theLargestPageAndTheLastOneCanBeAskedFor() {
        final Pageable largest = PageRequest.of(ListOrder.MAX_PAGE, ListOrder.MAX_SIZE);
        assertThat(this.order.of(largest).getPageSize()).isEqualTo(2000);
    }

    @Test
    void aLargerPageIsRefused() {
        final Pageable larger = PageRequest.of(0, ListOrder.MAX_SIZE + 1);
        assertThatThrownBy(() -> this.order.of(larger))
                .isInstanceOf(InvalidListRequestException.class).hasMessage("A page holds 2000 elements at most");
    }

    @Test
    void aPageFurtherThanTheLastOneIsRefused() {
        final Pageable further = PageRequest.of(ListOrder.MAX_PAGE + 1, 1);
        assertThatThrownBy(() -> this.order.of(further))
                .isInstanceOf(InvalidListRequestException.class).hasMessageContaining("1073741");
    }

    @Test
    void anOrderByAFieldThatTheListDoesNotHaveIsRefused() {
        final Pageable unlisted = PageRequest.of(0, 5, Sort.by("name", "parentId"));
        assertThatThrownBy(() -> this.order.of(unlisted))
                .isInstanceOf(InvalidListRequestException.class).hasMessage("The list cannot be sorted by parentId");
    }

    @Test
    void aListIsSortableByItsUsualOrderTheIdAndWhatIsAdded() {
        assertThat(ListOrder.by("name", "surname").alsoSortableBy("mail").sortableFields())
                .containsExactlyInAnyOrder("id", "name", "surname", "mail");
    }

}
