package edu.lyra.members.api.config.web;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

import edu.lyra.members.api.config.jpa.ListOrder;
import org.springframework.core.ResolvableType;
import org.springframework.hateoas.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.method.HandlerMethod;

/**
 * What a list accepts to choose a page of it. Spring Data takes any text, and then uses a default instead of a wrong
 * number, or leaves it to the query to fail on a wrong field.
 *
 * @param sortFields the fields it can be sorted by: those it shows of its elements, whose names are the same in the
 *                   entities
 *
 * @author Esteban Cristóbal Rodríguez
 */
record ListParameters(List<String> sortFields) {

    /** The query parameter with the number of the page. */
    static final String PAGE = "page";

    /** The query parameter with the size of the page. */
    static final String SIZE = "size";

    /** The query parameter with the order of the list. */
    static final String SORT = "sort";

    /** The query parameters of a list: no other request has any. */
    static final Set<String> NAMES = Set.of(PAGE, SIZE, SORT);

    /** The largest page. */
    static final long MAX_SIZE = ListOrder.MAX_SIZE;

    /** The last page that can be asked for. */
    static final long MAX_PAGE = ListOrder.MAX_PAGE;

    private static final Set<String> DIRECTIONS = Set.of("asc", "desc");

    /**
     * Finds out what the list that a controller method returns accepts.
     *
     * @param method the controller method
     *
     * @return what it accepts, or empty if the method does not return a page
     */
    static Optional<ListParameters> of(final HandlerMethod method) {
        final ResolvableType returned = ResolvableType.forMethodReturnType(method.getMethod());
        final boolean        entity   = ResponseEntity.class.equals(returned.resolve());
        final ResolvableType body     = entity ? returned.getGeneric() : returned;
        return Optional.ofNullable(body.as(PagedModel.class).getGeneric().resolve()).map(
                element -> new ListParameters(Stream.of(element.getDeclaredFields())
                                                    .filter(Predicate.not(Field::isSynthetic)).map(Field::getName)
                                                    .toList()));
    }

    /**
     * Checks the value of a query parameter.
     *
     * @param name  the parameter's name
     * @param value its value
     *
     * @return {@code false} if a list has no such parameter, or it can't have that value
     */
    boolean accept(final String name, final String value) {
        return switch(name) {
            case PAGE -> isBetween(0, MAX_PAGE, value);
            case SIZE -> isBetween(1, MAX_SIZE, value);
            case SORT -> value.matches(this.sortPattern()) && namesEachFieldOnce(value);
            default -> false;
        };
    }

    /**
     * What the description says of a value of {@link #SORT}: also that it names no field twice. Only for the
     * description, since matching it takes long for a very long value: {@link #accept} looks for them on its own.
     *
     * @return a regular expression that matches the whole value
     */
    String publishedSortPattern() {
        final String noFieldTwice = "^(?!.*\\b(%s)\\b.*\\b\\1\\b)".formatted(String.join("|", this.sortFields));
        return noFieldTwice + this.sortPattern().substring(1);
    }

    private static boolean namesEachFieldOnce(final String value) {
        final List<String> fields = Stream.of(value.split(",")).filter(Predicate.not(DIRECTIONS::contains)).toList();
        return fields.stream().distinct().count() == fields.size();
    }

    private static boolean isBetween(final long minimum, final long maximum, final String value) {
        return value.matches("\\d{1,10}") && Long.parseLong(value) >= minimum && Long.parseLong(value) <= maximum;
    }

    /**
     * Describes a value of {@link #SORT}: some fields, and then the direction that all of them take. It has no more
     * fields than the list can be sorted by: a longer one overflows the stack of whoever matches it.
     *
     * @return a regular expression that matches the whole value
     */
    String sortPattern() {
        return String.format(Locale.ROOT, "^(%1$s)(,(%1$s)){0,%2$d}(,(asc|desc))?$",
                             String.join("|", this.sortFields), this.sortFields.size() - 1);
    }

}
