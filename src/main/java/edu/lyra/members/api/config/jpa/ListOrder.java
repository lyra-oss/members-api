package edu.lyra.members.api.config.jpa;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import edu.lyra.members.api.exceptions.InvalidListRequestException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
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
    private final Set<String> texts;

    /**
     * Creates the usual order of a list, which can also be sorted by the id and by each of these fields.
     *
     * @param fields the fields of the entity to sort by, from the first to the last
     *
     * @return the order
     */
    public static ListOrder by(final String... fields) {
        return new ListOrder(Sort.by(fields), Set.of(), Set.of()).alsoSortableBy(ID).alsoSortableBy(fields);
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
        return new ListOrder(this.usual, Set.copyOf(all), this.texts);
    }

    /**
     * Sorts these fields by their {@link SortKey}: the entity keeps each key in a field named after it.
     *
     * @param fields the fields of the entity that hold a text
     *
     * @return the same order, which queries them by their keys
     */
    public ListOrder withSortKeys(final String... fields) {
        return new ListOrder(this.usual, this.sortable, Set.of(fields));
    }

    /**
     * @return the fields a caller may sort by
     */
    public Set<String> sortableFields() {
        return this.sortable;
    }

    /**
     * Queries a page in its order. The page that comes back has the order in the fields that a caller knows, which the
     * links to the other pages carry: the sort keys are only in the query.
     *
     * @param <T>      what the page lists
     * @param pageable the requested page, with or without an order
     * @param query    the query, which gets the order with the sort keys
     *
     * @return the page that the query finds
     *
     * @throws InvalidListRequestException if the page is too large or too far, or the order has another field
     */
    public <T> Page<T> page(final Pageable pageable, final Function<Pageable, Page<T>> query) {
        final Page<T> found = query.apply(this.of(pageable));
        return new PageImpl<>(found.getContent(), this.asked(pageable), found.getTotalElements());
    }

    /**
     * Gives a page the order to query it in.
     *
     * @param pageable the requested page, with or without an order
     *
     * @return the same page, with the order that the query takes: a text is sorted by its {@link SortKey}
     *
     * @throws InvalidListRequestException if the page is too large or too far, or the order has another field
     */
    public Pageable of(final Pageable pageable) {
        final Pageable asked = this.asked(pageable);
        return PageRequest.of(asked.getPageNumber(), asked.getPageSize(), this.bySortKeys(asked.getSort()));
    }

    private Pageable asked(final Pageable pageable) {
        this.verify(pageable);
        final Sort order = onceEach(pageable.getSortOr(this.usual));
        // The links to the other pages carry this order, so the id is already there when one of them is followed.
        final Sort total = order.getOrderFor(ID) == null ? order.and(Sort.by(ID)) : order;
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), total);
    }

    // A field that is asked for again orders nothing more, but would be one more column for the database to sort by.
    private static Sort onceEach(final Sort order) {
        return Sort.by(new ArrayList<>(order.stream().collect(Collectors.toMap(
                Sort.Order::getProperty, Function.identity(), (first, again) -> first, LinkedHashMap::new)).values()));
    }

    private Sort bySortKeys(final Sort asked) {
        final List<Sort.Order> orders = asked.toList();
        final int              id     = orders.stream().map(Sort.Order::getProperty).toList().indexOf(ID);
        final List<Sort.Order> first  = orders.subList(0, id);
        final List<Sort.Order> total  = new ArrayList<>(first.stream().map(this::byItsKey).toList());
        // Texts with the same key, as "ana" and "Ána", still need an order among them.
        first.stream().filter(order -> this.texts.contains(order.getProperty())).forEach(total::add);
        total.addAll(orders.subList(id, orders.size()));
        return Sort.by(total);
    }

    private Sort.Order byItsKey(final Sort.Order order) {
        return this.texts.contains(order.getProperty()) ?
                order.withProperty(order.getProperty() + SortKey.SUFFIX) : order;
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
