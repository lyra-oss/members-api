package edu.lyra.members.api.environment;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * How many milliseconds a connection adds to every answer: from {@code min} to {@code max}, at random each time.
 */
record Latency(int min, int max) {

    private static final Pattern RANGE = Pattern.compile("(\\d{1,5})(?:-(\\d{1,5}))?");

    Latency {
        if(min > max) {
            throw new IllegalArgumentException("A latency goes from less to more, not " + min + "-" + max);
        }
    }

    /**
     * @param text a number of milliseconds ({@code 5}) or a range of them ({@code 20-80})
     */
    static Latency parse(final String text) {
        final Matcher range = RANGE.matcher(text);
        if(! range.matches()) {
            throw new IllegalArgumentException("A latency is like 5 or 20-80, in milliseconds, not " + text);
        }
        final int min = Integer.parseInt(range.group(1));
        return new Latency(min, range.group(2) == null ? min : Integer.parseInt(range.group(2)));
    }

    /**
     * The middle of the range, as Toxiproxy has it: it adds from {@code middle - jitter} to one less than
     * {@code middle + jitter}. That is always an even number of values, so a range with an odd number loses its last.
     */
    int middle() {
        return this.min + this.jitter();
    }

    int jitter() {
        return (this.max - this.min + 1) / 2;
    }

}
