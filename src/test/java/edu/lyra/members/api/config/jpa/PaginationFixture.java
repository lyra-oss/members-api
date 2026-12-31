package edu.lyra.members.api.config.jpa;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.IntFunction;

import org.hibernate.Session;
import org.hibernate.stat.Statistics;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import static org.junit.jupiter.api.Assertions.assertEquals;

public abstract class PaginationFixture
        extends PaginationSeedFixture {

    protected static final long QUERY_PLUS_COUNT = 2L;

    protected static final long QUERY_ONLY = 1L;

    /**
     * Walks every page of a query and checks both halves of the paging contract at once: the pages partition the
     * expected ids exactly once, report a stable total, and each costs one query plus its count - never one query per
     * row.
     *
     * @param what     what is being paged, for assertion messages
     * @param expected the ids the pages must add up to, in the order the query promises
     * @param fetch    fetches the given page
     * @param idOf     reads an element's id
     * @param <T>      the element type
     */
    protected <T> void assertPaging(
            final String what,
            final List<UUID> expected,
            final IntFunction<Page<T>> fetch,
            final Function<T, UUID> idOf
    ) {
        final int        pages = (expected.size() + PAGE_SIZE - 1) / PAGE_SIZE;
        final List<UUID> seen  = new ArrayList<>();

        for(int number = 0; number < pages; number++) {
            this.entityManager.clear();
            final Statistics statistics = this.clearedStatistics();

            final Page<T>    page    = fetch.apply(number);
            final List<UUID> content = page.getContent().stream().map(idOf).toList();

            final boolean full = content.size() == PAGE_SIZE;
            assertEquals(full ? QUERY_PLUS_COUNT : QUERY_ONLY, statistics.getPrepareStatementCount(),
                         "%s: page %d must cost one query plus its count, never one query per row".formatted(what,
                                                                                                             number));
            assertEquals(expected.size(), page.getTotalElements(),
                         "%s: page %d must report the number of entities, not of joined rows".formatted(what, number));
            assertEquals(pages, page.getTotalPages(),
                         "%s: page %d reports the wrong page count".formatted(what, number));
            assertEquals(content.size(), content.stream().distinct().count(),
                         "%s: page %d contains the same entity more than once".formatted(what, number));
            seen.addAll(content);
        }

        assertEquals(expected.size(), seen.size(),
                     "%s: the pages must add up to the whole result set, with nothing skipped or repeated".formatted(
                             what));
        assertEquals(expected, seen, "%s: the pages must cover the result set in the promised order".formatted(what));
    }

    protected static Pageable inOrder(final ListOrder order, final int page) {
        return order.of(PageRequest.of(page, PAGE_SIZE));
    }

    protected Statistics clearedStatistics() {
        final Statistics statistics = this.em.unwrap(Session.class).getSessionFactory().getStatistics();
        statistics.clear();
        return statistics;
    }

}
