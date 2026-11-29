package com.barisdurak.network.tests;

import com.barisdurak.network.pages.Header;
import com.barisdurak.network.pages.HomePage;
import com.barisdurak.network.pages.ProductListPage;
import com.barisdurak.network.support.BaseTest;
import com.barisdurak.network.support.Steps;
import com.barisdurak.network.support.Text;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Epic("Shopping")
@Feature("Search")
class SearchTest extends BaseTest {

    private final HomePage home = new HomePage();
    private final Header header = new Header();
    private final ProductListPage results = new ProductListPage();

    /**
     * Data-driven: one test method, three searches. Adding a case is adding a string.
     * <p>
     * The assertion is "most results are relevant" (at least half of the titles contain the term) rather
     * than "every result matches". The catalogue changes daily and the search can legitimately return a
     * related item, so an exact rule would fail for reasons that are not bugs, while "half" still fails
     * loudly if search ever returns unrelated products.
     */
    @ParameterizedTest(name = "searching for ''{0}'' returns mostly matching products")
    @ValueSource(strings = {"gömlek", "pantolon", "ceket"})
    @Tag("smoke")
    void searchReturnsRelevantProducts(String term) {
        Steps.run("Search for '" + term + "'", () -> {
            home.open();
            header.search(term);
            results.waitUntilLoaded();
        });

        List<String> titles = results.titles();
        long matching = titles.stream()
                .filter(title -> Text.normalise(title).contains(Text.normalise(term)))
                .count();

        assertThat(titles).as("search results for '%s'", term).isNotEmpty();
        assertThat(matching)
                .as("results whose title contains '%s' (%d of %d)", term, matching, titles.size())
                .isGreaterThanOrEqualTo((long) Math.ceil(titles.size() / 2.0));
    }
}
