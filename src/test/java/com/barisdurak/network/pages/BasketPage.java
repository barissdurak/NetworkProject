package com.barisdurak.network.pages;

import com.barisdurak.network.config.TestConfig;
import com.barisdurak.network.domain.BasketItem;
import com.barisdurak.network.domain.Prices;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

import java.util.List;

public class BasketPage extends BasePage {

    private static final By TITLE = By.cssSelector("div.cartList__title strong");
    // While the basket loads, the site first renders grey skeleton rows with the same "cartItem" class plus
    // "-lazy" and empty children, so a bare "div.cartItem" matches placeholders that have no title, price or
    // buttons yet. The "favorites" panel below the basket reuses the same markup, hence the section scope.
    private static final By ITEM = By.cssSelector("section.cartList:not(.-favoriteHistory) div.cartItem:not(.-lazy)");
    private static final By ITEM_NAME = By.cssSelector(".cartItem__title");
    private static final By ITEM_PRICE = By.cssSelector(".cartItem__price.-sale");
    private static final By ITEM_SIZE = By.cssSelector(".cartItem__attr.-size .cartItem__attrValue");
    private static final By REMOVE_BUTTON = By.cssSelector("button.cartItem__button.-remove");

    // Removing asks for confirmation. Matching the button by its visible label (Evet = Yes) because the
    // "Yes" and "No" buttons share the same CSS classes and cannot be told apart by class.
    private static final By CONFIRM_REMOVE =
            By.xpath("//*[contains(@class,'n-modal__footer')]//button[normalize-space()='Evet']");

    private static final By EMPTY_TITLE = By.cssSelector(".cartEmpty__title");

    /**
     * Opens the basket by URL instead of clicking through the mini-cart popup.
     * The popup is optional UI that depends on viewport and hover state and is not what these tests verify;
     * the basket page is. Navigating directly removes a whole class of flakiness without weakening the check.
     */
    public BasketPage open() {
        driver().get(TestConfig.baseUrl() + "cart");
        actions.waitForPageReady();
        // Either the list or the empty state means the page has finished rendering.
        actions.waitUntil("basket page to render",
                d -> !d.findElements(ITEM).isEmpty() || !d.findElements(EMPTY_TITLE).isEmpty());
        return this;
    }

    public String title() {
        return actions.text(TITLE);
    }

    public int itemCount() {
        return actions.findAll(ITEM).size();
    }

    public List<BasketItem> items() {
        return actions.findAll(ITEM).stream()
                .map(row -> new BasketItem(
                        row.findElement(ITEM_NAME).getText().trim(),
                        Prices.parse(row.findElement(ITEM_PRICE).getText()),
                        row.findElement(ITEM_SIZE).getText().trim()))
                .toList();
    }

    /** Removes the first line and confirms the dialog, then waits until the line is really gone. */
    public void removeFirstItem() {
        int before = itemCount();
        WebElement removeButton = actions.findAll(ITEM).get(0).findElement(REMOVE_BUTTON);
        actions.safeClick(removeButton);
        actions.safeClick(CONFIRM_REMOVE);
        actions.waitUntil("basket to drop below " + before + " item(s)", d -> d.findElements(ITEM).size() < before);
    }

    public boolean isEmpty() {
        return actions.isDisplayed(EMPTY_TITLE);
    }

    public String emptyMessage() {
        return actions.text(EMPTY_TITLE);
    }
}
