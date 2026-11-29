package com.barisdurak.network.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebElement;

/**
 * The site header that appears on every page: login entry, search and basket badge.
 * Modelled as its own page object (a "component") so each page does not repeat these locators.
 */
public class Header extends BasePage {

    private static final By LOGIN_LINK = By.cssSelector("a.new-header__link.-customer");
    private static final By CART_LINK = By.cssSelector("a.new-header__link.-cart");

    // Search is a two-step UI: a trigger button reveals the input. The trigger exists several times in the
    // DOM (desktop, mobile), which is why it is resolved with firstDisplayed.
    private static final By SEARCH_TRIGGER = By.cssSelector("button.new-header__search");
    private static final By SEARCH_INPUT = By.cssSelector("input#search.quickSearch__input");

    public void goToLogin() {
        actions.safeClick(LOGIN_LINK);
        actions.waitForUrlContains("/customer/login");
    }

    /** Opens the search box, types the term and submits with Enter, then waits for the results page. */
    public void search(String term) {
        boolean inputAlreadyOpen = actions.findAll(SEARCH_INPUT).stream().anyMatch(WebElement::isDisplayed);
        if (!inputAlreadyOpen) {
            actions.safeClick(actions.firstDisplayed(SEARCH_TRIGGER));
        }
        actions.type(SEARCH_INPUT, term);
        actions.press(SEARCH_INPUT, Keys.ENTER);
        actions.waitForUrlContains("/search");
    }

    /**
     * Number shown on the basket icon, 0 when there is no badge.
     * <p>
     * Read with the textContent attribute instead of getText(): getText() returns only what is visible
     * on screen and comes back empty if the badge is clipped by the header layout.
     */
    public int cartCount() {
        if (actions.findAll(CART_LINK).isEmpty()) {
            return 0;
        }
        String raw = actions.findAll(CART_LINK).get(0).getAttribute("textContent");
        String digits = raw == null ? "" : raw.replaceAll("\\D", "");
        return digits.isEmpty() ? 0 : Integer.parseInt(digits);
    }

    /**
     * Waits until the basket badge shows the expected number.
     * This is the real signal that "add to basket" finished. The old approach was to sleep for a couple of
     * seconds and hope; waiting on the badge is both faster and deterministic.
     */
    public void waitForCartCount(int expected) {
        actions.waitUntil("basket badge to show " + expected, d -> cartCount() == expected);
    }
}
