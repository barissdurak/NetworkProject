package com.barisdurak.network.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

import java.util.List;

/** A listing of product cards: a category page or a search result page (both use the same markup). */
public class ProductListPage extends BasePage {

    private static final By CARD = By.cssSelector("div.products__item");
    private static final By CARD_TITLE = By.cssSelector(".product__title");
    // The image link is the card's primary navigation target. The card also contains a quick-add overlay,
    // so clicking "the first anchor" is ambiguous; the image wrapper is explicit.
    private static final By CARD_LINK = By.cssSelector("a.product__imageWrapper");

    /**
     * Waits until at least one card has real content. Cards are drawn by JavaScript, and the list is drawn
     * again once the data arrives, so a card that exists but has no title yet is a placeholder, not a product.
     */
    public ProductListPage waitUntilLoaded() {
        actions.waitUntil("at least one product card with a title",
                d -> d.findElements(CARD_TITLE).stream().anyMatch(title -> !title.getText().isBlank()));
        return this;
    }

    public int size() {
        return actions.findAll(CARD).size();
    }

    /** All card titles. Re-reads the list until it is stable, because the page re-renders it after load. */
    public List<String> titles() {
        return actions.waitUntil("every product card to show a title", d -> {
            List<String> titles = d.findElements(CARD).stream()
                    .map(card -> card.findElement(CARD_TITLE).getText().trim())
                    .toList();
            return !titles.isEmpty() && titles.stream().noneMatch(String::isEmpty) ? titles : null;
        });
    }

    public String titleAt(int index) {
        return actions.waitUntil("title of product card " + index, d -> {
            List<WebElement> cards = d.findElements(CARD);
            if (index >= cards.size()) {
                return null;
            }
            String title = cards.get(index).findElement(CARD_TITLE).getText().trim();
            return title.isEmpty() ? null : title;
        });
    }

    /** Opens the product card at the given position and waits for the detail page to load. */
    public void openProductAt(int index) {
        // The card is looked up again on every poll instead of being kept from an earlier read: if the list
        // is re-rendered in between, a kept reference points at a removed element (StaleElementReferenceException).
        WebElement link = actions.waitUntil("link of product card " + index, d -> {
            List<WebElement> cards = d.findElements(CARD);
            return index < cards.size() ? cards.get(index).findElement(CARD_LINK) : null;
        });
        // Scroll first: the list lazy-loads images and a sticky header can cover cards near the top.
        actions.scrollIntoView(link);
        actions.safeClick(link);
    }
}
