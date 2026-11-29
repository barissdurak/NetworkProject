package com.barisdurak.network.support;

import java.util.Locale;

/**
 * Text comparison helpers for a Turkish-language site.
 * <p>
 * Two things break naive string checks here. First, Turkish has a dotted and a dotless i
 * ("I" lower-cases to "ı", "İ" lower-cases to "i"), so {@code toLowerCase()} with the machine's default
 * locale gives different results on a Turkish laptop and on an English CI runner. Second, WebDriver's
 * {@code getText()} returns text after CSS {@code text-transform}, so a heading written as "Alışveriş" in
 * the HTML can arrive as "ALIŞVERİŞ". Normalising both sides with an explicit Turkish locale makes the
 * comparison independent of both.
 */
public final class Text {

    private static final Locale TR = Locale.forLanguageTag("tr");

    private Text() {
    }

    /** Trims, collapses runs of whitespace and lower-cases with the Turkish locale. */
    public static String normalise(String text) {
        return text == null ? "" : text.trim().replaceAll("\\s+", " ").toLowerCase(TR);
    }
}
