package edu.lyra.members.api.config.jpa;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

import lombok.experimental.UtilityClass;

/**
 * What a text is sorted by: its letters in lower case and without accents, and "ñ" after "n". Aurora DSQL compares text
 * byte by byte, where "Zoe" comes before "ana" and "Ángel" after both. An entity keeps the key of each text that its
 * lists sort by in a column of its own, which {@link ListOrder} sorts by. The key is never longer than twice the text.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@UtilityClass
public class SortKey {

    /** What follows the name of a field in the name of the field that holds its key. */
    static final String SUFFIX = "Order";

    private static final Pattern ACCENTS = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");

    /**
     * Gives a text its key.
     *
     * @param text what the list shows
     *
     * @return what to sort it by
     */
    public static String of(final String text) {
        // "ñ" is a letter of its own, which an accent's removal would turn into "n": "~" comes after every letter.
        final String lower = Normalizer.normalize(text, Normalizer.Form.NFC).toLowerCase(Locale.ROOT)
                                       .replace("ñ", "n~");
        final String bare  = ACCENTS.matcher(Normalizer.normalize(lower, Normalizer.Form.NFD)).replaceAll("");
        return Normalizer.normalize(bare, Normalizer.Form.NFC);
    }

}
