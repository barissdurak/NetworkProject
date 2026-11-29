package com.barisdurak.network.pages;

import com.barisdurak.network.config.WaitConfig;
import com.barisdurak.network.domain.Prices;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

import java.math.BigDecimal;
import java.util.Optional;

public class ProductPage extends BasePage {

    private static final By NAME = By.cssSelector("h1.productName");
    // "-actual" is the price the customer pays now; other price elements on the page belong to
    // recommended products or campaign text and must not be read by mistake.
    private static final By PRICE = By.cssSelector(".prices__item.-actual");
    private static final By SIZE_BUTTON = By.cssSelector("div.size-selector__body button.size");
    private static final By ADD_TO_BASKET = By.cssSelector("div.size-selector__footer button.button.-primary");

    /** The detail page is loaded when the product title is on screen (readyState alone is not enough on a SPA). */
    public ProductPage waitUntilLoaded() {
        actions.visible(NAME);
        return this;
    }

    public String name() {
        return actions.text(NAME);
    }

    public BigDecimal price() {
        return Prices.parse(actions.firstDisplayed(PRICE).getText());
    }

    /**
     * Selects the first size that can actually be bought and returns its label,
     * or empty when the product is sold out in every size.
     * <p>
     * An unavailable size stays in the DOM, so "present" does not mean "buyable": it must be displayed,
     * enabled and not styled as disabled. Returning an Optional lets the caller choose another product
     * instead of the test failing on stock that changes by the hour.
     */
    public Optional<String> selectFirstAvailableSize() {
        // Some products (one-size items such as belts or socks) have no size selector at all. Waiting only a
        // short, optional time for it lets the caller move on to another product instead of timing out.
        if (!actions.isDisplayed(SIZE_BUTTON, WaitConfig.optionalTimeout())) {
            return Optional.empty();
        }
        return actions.findAll(SIZE_BUTTON).stream()
                .filter(WebElement::isDisplayed)
                .filter(WebElement::isEnabled)
                .filter(b -> !String.valueOf(b.getAttribute("class")).toLowerCase().contains("disabled"))
                .findFirst()
                .map(button -> {
                    String label = button.getText().trim();
                    actions.safeClick(button);
                    return label;
                });
    }

    /**
     * Adds the product to the basket. firstUsable waits for the button to leave its disabled state,
     * which only happens after a size has been selected.
     */
    public void addToBasket() {
        actions.safeClick(actions.firstUsable(ADD_TO_BASKET));
    }

    /** Browser back to the listing this product was opened from. Lives here so flows never touch the driver. */
    public void backToList() {
        driver().navigate().back();
    }
}
