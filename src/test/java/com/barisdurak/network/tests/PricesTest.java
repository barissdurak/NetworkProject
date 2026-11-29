package com.barisdurak.network.tests;

import com.barisdurak.network.domain.Prices;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Plain unit test: no browser, runs in milliseconds. Price parsing is pure logic that the basket tests
 * depend on, so it is verified on its own, where a failure points straight at the parser instead of at a
 * browser scenario.
 */
@Tag("unit")
class PricesTest {

    @ParameterizedTest(name = "\"{0}\" parses to {1}")
    @CsvSource(delimiter = '|', value = {
            "13.999,00 TL                                   | 13999.00",
            "999,00 TL                                      | 999.00",
            "8399,40                                        | 8399.40",
            "1.299.000,50 TL                                | 1299000.50",
            "8.999 TL                                       | 8999",
            "13.999,00 TL 2 Ürüne Sepette 8.399,40 TL       | 13999.00"
    })
    void parsesTurkishFormattedAmounts(String text, String expected) {
        assertThat(Prices.parse(text)).isEqualByComparingTo(new BigDecimal(expected));
    }

    @Test
    void rejectsTextWithoutAnAmount() {
        assertThatThrownBy(() -> Prices.parse("Tükendi"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("No price found");
    }
}
