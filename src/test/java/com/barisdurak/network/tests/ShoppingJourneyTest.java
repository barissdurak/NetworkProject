package com.barisdurak.network.tests;

import com.barisdurak.network.config.TestConfig;
import com.barisdurak.network.domain.BasketItem;
import com.barisdurak.network.domain.ProductInfo;
import com.barisdurak.network.flows.ShoppingFlow;
import com.barisdurak.network.pages.BasketPage;
import com.barisdurak.network.pages.Header;
import com.barisdurak.network.pages.LoginPage;
import com.barisdurak.network.pages.ProductListPage;
import com.barisdurak.network.support.BaseTest;
import com.barisdurak.network.support.Steps;
import com.barisdurak.network.support.Text;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * One continuous customer journey in a single browser: search, add to basket, check the basket, remove the
 * item and (when an account is configured) log in.
 * <p>
 * The rest of the suite uses one small test per behaviour and a fresh browser each time, which is what
 * makes failures easy to locate. This test is the opposite on purpose: a demo and a sanity check that the
 * pieces work together in one session, easy to watch from start to finish. Run it alone with
 * {@code mvn test -Dtest=ShoppingJourneyTest}.
 */
@Epic("Shopping")
@Feature("End to end")
class ShoppingJourneyTest extends BaseTest {

    private final ShoppingFlow shopping = new ShoppingFlow();
    private final Header header = new Header();
    private final ProductListPage results = new ProductListPage();
    private final BasketPage basket = new BasketPage();
    private final LoginPage loginPage = new LoginPage();

    @Test
    @Tag("e2e")
    @DisplayName("A customer searches, fills the basket, empties it and logs in, all in one session")
    void customerJourney() {
        // 1. Search
        shopping.openHomepage();
        Steps.run("Search for 'gömlek'", () -> {
            header.search("gömlek");
            results.waitUntilLoaded();
        });
        List<String> titles = results.titles();
        long matching = titles.stream()
                .filter(title -> Text.normalise(title).contains(Text.normalise("gömlek")))
                .count();
        assertThat(titles).as("search results").isNotEmpty();
        assertThat(matching).as("results matching the term (%d of %d)", matching, titles.size())
                .isGreaterThanOrEqualTo((long) Math.ceil(titles.size() / 2.0));

        // 2. Add a random in-stock product to the basket
        ProductInfo product = shopping.openHomepage().addRandomMenProductToBasket(TestConfig.newRandom());

        // 3. The basket shows exactly that product, at a price no higher than listed
        Steps.run("Open the basket", basket::open);
        assertThat(basket.items()).as("basket lines").hasSize(1);
        BasketItem line = basket.items().get(0);
        assertThat(Text.normalise(line.name())).as("product name in basket")
                .isEqualTo(Text.normalise(product.name()));
        assertThat(Text.normalise(line.size())).as("selected size in basket")
                .isEqualTo(Text.normalise(product.size()));
        assertThat(line.price()).as("basket price vs listed price").isLessThanOrEqualTo(product.price());

        // 4. Remove it again
        Steps.run("Remove the item and confirm", basket::removeFirstItem);
        assertThat(basket.isEmpty()).as("empty basket state is shown").isTrue();

        // 5. Log in, only when an account is configured (otherwise this step is simply not part of the journey)
        if (TestConfig.hasCredentials()) {
            // The basket page has a reduced header without the account link, so go back to the homepage first.
            shopping.openHomepage().loginAs(TestConfig.username(), TestConfig.password());
            assertThat(loginPage.isOnLoginUrl()).as("still on the login page after logging in").isFalse();
        }
    }
}
