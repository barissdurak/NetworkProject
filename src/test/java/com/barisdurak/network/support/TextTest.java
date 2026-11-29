package com.barisdurak.network.support;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

/** The Turkish dotted/dotless i is the classic way a string comparison passes on one machine and fails on another. */
@Tag("unit")
class TextTest {

    @ParameterizedTest(name = "\"{0}\" normalises to \"{1}\"")
    @CsvSource(delimiter = '|', value = {
            "ISPARTA                  | ısparta",
            "İSTANBUL                 | istanbul",
            "  Alışveriş   SEPETİM    | alışveriş sepetim",
            "GÖMLEK                   | gömlek"
    })
    void lowerCasesWithTurkishRules(String input, String expected) {
        assertThat(Text.normalise(input)).isEqualTo(expected);
    }

    @Test
    void treatsAnUpperCaseTitleAndItsHtmlSourceAsEqual() {
        // getText() returns text after CSS text-transform, so the page can show "GÖMLEK" for "Gömlek".
        assertThat(Text.normalise("GÖMLEK")).isEqualTo(Text.normalise("Gömlek"));
    }

    @Test
    void turnsNullIntoAnEmptyString() {
        assertThat(Text.normalise(null)).isEmpty();
    }
}
