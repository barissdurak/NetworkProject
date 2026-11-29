package com.barisdurak.network.flows;

import com.barisdurak.network.domain.ProductInfo;
import com.barisdurak.network.pages.Header;
import com.barisdurak.network.pages.HomePage;
import com.barisdurak.network.pages.LoginPage;
import com.barisdurak.network.pages.ProductListPage;
import com.barisdurak.network.pages.ProductPage;
import com.barisdurak.network.support.Steps;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;
import java.util.Random;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Business-level steps composed from page objects, so a test reads as a scenario
 * ("open the site, add a random product") rather than a sequence of clicks.
 * <p>
 * Flows perform actions and return data; they do not assert. Whether the result is correct is the
 * test's decision, which keeps every expectation visible in the test method itself.
 */
public class ShoppingFlow {

    private static final Logger log = LoggerFactory.getLogger(ShoppingFlow.class);

    /** How many products to try before giving up because everything we picked was sold out. */
    private static final int MAX_PRODUCT_ATTEMPTS = 5;

    private final HomePage home = new HomePage();
    private final Header header = new Header();
    private final LoginPage loginPage = new LoginPage();
    private final ProductListPage productList = new ProductListPage();
    private final ProductPage productPage = new ProductPage();

    public ShoppingFlow openHomepage() {
        Steps.run("Open the homepage", home::open);
        return this;
    }

    public ShoppingFlow loginAs(String email, String password) {
        Steps.run("Log in with the test account", () -> {
            header.goToLogin();
            loginPage.loginAs(email, password);
        });
        return this;
    }

    /**
     * Opens the men's category, picks a product at random and adds one in-stock size to the basket.
     * Returns what was added so the test can compare it with what the basket shows.
     */
    public ProductInfo addRandomMenProductToBasket(Random random) {
        AtomicReference<ProductInfo> added = new AtomicReference<>();
        Steps.run("Open the men's category", () -> {
            home.openMenCategory();
            productList.waitUntilLoaded();
        });
        Steps.run("Add a random in-stock product to the basket", () -> added.set(pickAndAdd(random)));
        return added.get();
    }

    /**
     * Stock changes by the hour, so a product picked at random may have no size left. Instead of failing the
     * run on data we do not control, move on to another product, a bounded number of times.
     */
    private ProductInfo pickAndAdd(Random random) {
        for (int attempt = 1; attempt <= MAX_PRODUCT_ATTEMPTS; attempt++) {
            int index = random.nextInt(productList.size());
            String listedTitle = productList.titleAt(index);
            productList.openProductAt(index);
            productPage.waitUntilLoaded();

            Optional<String> size = productPage.selectFirstAvailableSize();
            if (size.isPresent()) {
                ProductInfo product = new ProductInfo(productPage.name(), productPage.price(), size.get());
                int before = header.cartCount();
                productPage.addToBasket();
                // The basket badge going up is the proof the add worked. No sleeping.
                header.waitForCartCount(before + 1);
                log.info("Added '{}' (size {}, price {}) to the basket", product.name(), product.size(), product.price());
                return product;
            }

            log.info("'{}' has no size in stock, trying another product ({}/{})", listedTitle, attempt, MAX_PRODUCT_ATTEMPTS);
            productPage.backToList();
            productList.waitUntilLoaded();
        }
        throw new AssertionError("No product with an available size found after " + MAX_PRODUCT_ATTEMPTS
                + " attempts. The category may be out of stock or its markup changed.");
    }
}
