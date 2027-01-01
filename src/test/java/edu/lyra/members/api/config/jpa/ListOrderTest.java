package edu.lyra.members.api.config.jpa;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import edu.lyra.members.api.exceptions.InvalidListRequestException;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.HateoasSortHandlerMethodArgumentResolver;
import org.springframework.web.util.UriComponentsBuilder;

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
    void aTextIsQueriedByItsSortKeyAndAnsweredByItsName() {
        final ListOrder                 text    = ListOrder.by("name", "surname").withSortKeys("name", "surname");
        final AtomicReference<Pageable> queried = new AtomicReference<>();
        final Sort                      asked   = Sort.by(Sort.Order.desc("surname"), Sort.Order.asc("name"));

        final Page<String> page = text.page(PageRequest.of(1, 2, asked), ordered -> {
            queried.set(ordered);
            return new PageImpl<>(List.of("c", "d"), ordered, 5);
        });

        assertThat(queried.get())
                .isEqualTo(text.of(PageRequest.of(1, 2, asked)))
                .isEqualTo(PageRequest.of(1, 2, Sort.by(Sort.Order.desc("surnameOrder"), Sort.Order.asc("nameOrder"),
                                                        Sort.Order.desc("surname"), Sort.Order.asc("name"),
                                                        Sort.Order.asc("id"))));
        assertThat(page.getSort()).isEqualTo(asked);
        assertThat(page.getContent()).containsExactly("c", "d");
        assertThat(page.getTotalElements()).isEqualTo(5);
    }

    @Test
    void whatIsNotATextIsQueriedAsItIs() {
        final ListOrder text = ListOrder.by("name").alsoSortableBy("birthdate").withSortKeys("name");
        final Sort      asked = Sort.by("birthdate", "id", "name");

        final Page<String> page = text.page(PageRequest.of(0, 2, asked), ordered -> {
            assertThat(ordered.getSort()).isEqualTo(asked);
            return Page.empty(ordered);
        });

        assertThat(page).isEmpty();
    }

    @Test
    void anOrderThatNamesAFieldAgainIsRefused() {
        final Pageable again = PageRequest.of(0, 5, Sort.by(Sort.Order.desc("mail"), Sort.Order.asc("name"),
                                                            Sort.Order.asc("mail")));
        assertThatThrownBy(() -> this.order.of(again))
                .isInstanceOf(InvalidListRequestException.class).hasMessage("The list is sorted by mail more than once");
    }

    @Test
    void theLinksToTheOtherPagesSortByOneParameter() {
        assertThat(this.sortOfTheLinks(PageRequest.of(0, 5, Sort.by(Sort.Direction.DESC, "mail"))))
                .containsExactly("mail,desc");
        assertThat(this.sortOfTheLinks(PageRequest.of(0, 5))).containsExactly("name,surname,asc");
    }

    private List<String> sortOfTheLinks(final Pageable asked) {
        final Page<String>         page = this.order.page(asked, Page::empty);
        final UriComponentsBuilder link = UriComponentsBuilder.newInstance();
        new HateoasSortHandlerMethodArgumentResolver().enhance(link, null, page.getSort());
        return link.build().getQueryParams().get("sort");
    }

    @Test
    void aListIsSortableByItsUsualOrderTheIdAndWhatIsAdded() {
        assertThat(ListOrder.by("name", "surname").alsoSortableBy("mail").sortableFields())
                .containsExactlyInAnyOrder("id", "name", "surname", "mail");
    }

}
