package edu.lyra.members.api.config.jpa;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;

import edu.lyra.members.api.exceptions.InvalidListRequestException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * The order of a list: the one that the caller asks for, or else the usual one. It also limits what may be asked,
 * whatever protocol asks: how large a page is, and by which fields the list is sorted. A field that the list does not
 * show is not one of them, since sorting by it would tell its values.
 *
 * <p>The id always comes last, so the order is total. Without one, nothing obliges the database to produce the same
 * order for each page's query, and {@code LIMIT}/{@code OFFSET} can then return a row on two pages and skip it on a
 * third.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class ListOrder {

    /** The largest page, which is also the largest that Spring Data returns. */
    public static final int MAX_SIZE = 2000;

    /** The last page that can be asked for: the query can't skip more elements than an {@code int} can count. */
    public static final int MAX_PAGE = Integer.MAX_VALUE / MAX_SIZE;

    private static final String ID = "id";

    private final Sort        usual;
    private final Set<String> sortable;

    /**
     * Creates the usual order of a list, which can also be sorted by the id and by each of these fields.
     *
     * @param fields the fields of the entity to sort by, from the first to the last
     *
     * @return the order
     */
    public static ListOrder by(final String... fields) {
        return new ListOrder(Sort.by(fields), Set.of()).alsoSortableBy(ID).alsoSortableBy(fields);
    }

    /**
     * Lets a caller sort by more fields than the usual order has.
     *
     * @param fields the fields of the entity
     *
     * @return the same order, which also accepts them
     */
    public ListOrder alsoSortableBy(final String... fields) {
        final Set<String> all = new HashSet<>(this.sortable);
        Stream.of(fields).forEach(all::add);
        return new ListOrder(this.usual, Set.copyOf(all));
    }

    /**
     * @return the fields a caller may sort by
     */
    public Set<String> sortableFields() {
        return this.sortable;
    }

    /**
     * Gives a page its order.
     *
     * @param pageable the requested page, with or without an order
     *
     * @return the same page, with the order to query it in
     *
     * @throws InvalidListRequestException if the page is too large or too far, or the order has another field
     */
    public Pageable of(final Pageable pageable) {
        this.verify(pageable);
        final Sort order = pageable.getSortOr(this.usual);
        // The links to the other pages carry this order, so the id is already there when one of them is followed.
        final Sort total = order.getOrderFor(ID) == null ? order.and(Sort.by(ID)) : order;
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), total);
    }

    private void verify(final Pageable pageable) {
        if(pageable.getPageSize() > MAX_SIZE) {
            throw new InvalidListRequestException("A page holds %d elements at most".formatted(MAX_SIZE));
        }
        if(pageable.getPageNumber() > MAX_PAGE) {
            throw new InvalidListRequestException("The last page that can be asked for is %d".formatted(MAX_PAGE));
        }
        pageable.getSort().stream().map(Sort.Order::getProperty).filter(field -> ! this.sortable.contains(field))
                .findFirst().ifPresent(field -> {
                    throw new InvalidListRequestException("The list cannot be sorted by " + field);
                });
    }

}
