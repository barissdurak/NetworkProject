package com.barisdurak.network.domain;

import java.math.BigDecimal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses prices as the site formats them ("13.999,00 TL": dot for thousands, comma for decimals).
 * <p>
 * Prices are compared as {@link BigDecimal}, never as strings or doubles: string comparison breaks on
 * formatting differences, and doubles cannot represent money exactly.
 */
public final class Prices {

    // First alternative: dot-grouped thousands (at least one group), e.g. 13.999,00
    // Second alternative: plain digits, e.g. 999,00 or 8399,40
    // The order matters: a regex takes the first alternative that matches, so the grouped form must come first.
    private static final Pattern AMOUNT =
            Pattern.compile("\\d{1,3}(?:\\.\\d{3})+(?:,\\d{1,2})?|\\d+(?:,\\d{1,2})?");

    private Prices() {
    }

    /**
     * Returns the FIRST amount found in the text. A product page can show campaign text next to the price
     * ("13.999,00 TL 2 Ürüne Sepette 8.399,40 TL"); the first amount is the listed price.
     */
    public static BigDecimal parse(String text) {
        if (text == null) {
            throw new IllegalArgumentException("Price text is null");
        }
        Matcher matcher = AMOUNT.matcher(text);
        if (!matcher.find()) {
            throw new IllegalArgumentException("No price found in: '" + text + "'");
        }
        String normalised = matcher.group().replace(".", "").replace(',', '.');
        return new BigDecimal(normalised);
    }
}
