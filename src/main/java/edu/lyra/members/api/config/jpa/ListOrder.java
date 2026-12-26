package edu.lyra.members.api.config.jpa;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * The order of a list: the one that the caller asks for, or else the usual one.
 *
 * <p>The id always comes last, so the order is total. Without one, nothing obliges the database to produce the same
 * order for each page's query, and {@code LIMIT}/{@code OFFSET} can then return a row on two pages and skip it on a
 * third.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class ListOrder {

    private static final String ID = "id";

    private final Sort usual;

    /**
     * Creates the usual order of a list.
     *
     * @param fields the fields of the entity to sort by, from the first to the last
     *
     * @return the order
     */
    public static ListOrder by(final String... fields) {
        return new ListOrder(Sort.by(fields));
    }

    /**
     * Gives a page its order.
     *
     * @param pageable the requested page, with or without an order
     *
     * @return the same page, with the order to query it in
     */
    public Pageable of(final Pageable pageable) {
        final Sort order = pageable.getSortOr(this.usual);
        // The links to the other pages carry this order, so the id is already there when one of them is followed.
        final Sort total = order.getOrderFor(ID) == null ? order.and(Sort.by(ID)) : order;
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), total);
    }

}
