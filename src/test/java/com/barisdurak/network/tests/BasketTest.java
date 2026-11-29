package com.barisdurak.network.tests;

import com.barisdurak.network.config.TestConfig;
import com.barisdurak.network.domain.BasketItem;
import com.barisdurak.network.domain.ProductInfo;
import com.barisdurak.network.flows.ShoppingFlow;
import com.barisdurak.network.pages.BasketPage;
import com.barisdurak.network.support.BaseTest;
import com.barisdurak.network.support.Steps;
import com.barisdurak.network.support.Text;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Basket scenarios. Most run as a guest: the basket does not need an account, and a guest session keeps the
 * tests independent of any shared test user (no leftover items from a previous run, safe to run in parallel).
 */
@Epic("Shopping")
@Feature("Basket")
class BasketTest extends BaseTest {

    private final ShoppingFlow shopping = new ShoppingFlow();
    private final BasketPage basket = new BasketPage();

    @Test
    @Tag("smoke")
    @DisplayName("A guest can add a product to the basket")
    void guestCanAddProductToBasket() {
        ProductInfo product = shopping.openHomepage().addRandomMenProductToBasket(TestConfig.newRandom());

        Steps.run("Open the basket", basket::open);

        assertThat(Text.normalise(basket.title())).isEqualTo(Text.normalise("Alışveriş Sepetim"));
        assertThat(basket.items()).as("basket lines").hasSize(1);

        BasketItem line = basket.items().get(0);
        assertThat(Text.normalise(line.name())).as("product name in basket").isEqualTo(Text.normalise(product.name()));
        assertThat(Text.normalise(line.size())).as("selected size in basket").isEqualTo(Text.normalise(product.size()));
    }

    /**
     * The invariant is "never more than advertised", not "exactly equal". The basket may apply a campaign
     * discount ("2 items, 40% off"), so equality would fail on a good day for the customer, while a basket
     * price higher than the listed price is always a defect.
     */
    @Test
    @Tag("regression")
    @DisplayName("The basket price never exceeds the price listed on the product page")
    void basketPriceDoesNotExceedListedPrice() {
        ProductInfo product = shopping.openHomepage().addRandomMenProductToBasket(TestConfig.newRandom());

        Steps.run("Open the basket", basket::open);

        BasketItem line = basket.items().get(0);
        assertThat(line.price())
                .as("basket price of '%s' vs listed price %s", product.name(), product.price())
                .isLessThanOrEqualTo(product.price());
    }

    @Test
    @Tag("regression")
    @DisplayName("Removing the only item leaves an empty basket")
    void removingTheOnlyItemEmptiesTheBasket() {
        shopping.openHomepage().addRandomMenProductToBasket(TestConfig.newRandom());
        Steps.run("Open the basket", basket::open);

        Steps.run("Remove the item and confirm", basket::removeFirstItem);

        assertThat(basket.isEmpty()).as("empty basket state is shown").isTrue();
        assertThat(Text.normalise(basket.emptyMessage())).isEqualTo(Text.normalise("Sepetinizde ürün bulunmamaktadır"));
    }

    @Test
    @Tag("regression")
    @DisplayName("A logged-in user can add a product to the basket")
    void loggedInUserCanAddProductToBasket() {
        Assumptions.assumeTrue(TestConfig.hasCredentials(),
                "No test account configured (set TEST_USERNAME / TEST_PASSWORD)");

        ProductInfo product = shopping.openHomepage()
                .loginAs(TestConfig.username(), TestConfig.password())
                .addRandomMenProductToBasket(TestConfig.newRandom());

        Steps.run("Open the basket", basket::open);

        // The account's basket may already contain earlier items, so check that OUR product is in it
        // instead of assuming the basket has exactly one line.
        assertThat(basket.items())
                .extracting(BasketItem::name)
                .map(Text::normalise)
                .contains(Text.normalise(product.name()));
    }
}
