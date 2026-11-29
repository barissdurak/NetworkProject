package com.barisdurak.network.actions;

import com.barisdurak.network.config.WaitConfig;
import com.barisdurak.network.driver.DriverManager;
import org.openqa.selenium.By;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.ElementNotInteractableException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedCondition;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.FluentWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.List;

/**
 * Every interaction with the browser goes through here, so waiting and retry policy live in one place.
 * <p>
 * Design rules:
 * <ul>
 *   <li><b>Condition-based waits only.</b> There is no {@code Thread.sleep} anywhere in the framework.
 *       A fixed sleep is either too short (flaky) or too long (slow) and hides what we are really waiting
 *       for. Waiting for a concrete condition is both faster and self-documenting.</li>
 *   <li><b>FluentWait ignoring stale elements.</b> The site is a Vue application that re-renders parts of
 *       the page after load. An element found a moment ago can be replaced in the DOM, which throws
 *       StaleElementReferenceException. Ignoring it while polling re-finds the element on the next tick
 *       instead of failing the test on a timing accident.</li>
 *   <li><b>Timeouts come from {@link WaitConfig}</b>, never from magic numbers in page objects.</li>
 * </ul>
 */
public class ElementActions {

    private static final Logger log = LoggerFactory.getLogger(ElementActions.class);

    private final OverlayGuard overlays;

    public ElementActions() {
        this(OverlayGuard.none());
    }

    /** @param overlays the pop-ups and banners of the site under test, dismissed when they intercept a click */
    public ElementActions(OverlayGuard overlays) {
        this.overlays = overlays;
    }

    private WebDriver driver() {
        return DriverManager.getDriver();
    }

    private FluentWait<WebDriver> waitFor(Duration timeout) {
        return new FluentWait<>(driver())
                .withTimeout(timeout)
                .pollingEvery(WaitConfig.polling())
                .ignoring(NoSuchElementException.class, StaleElementReferenceException.class);
    }

    // ------------------------------------------------------------------ finding

    public WebElement visible(By by) {
        return waitFor(WaitConfig.timeout())
                .withMessage("element to be visible: " + by)
                .until(ExpectedConditions.visibilityOfElementLocated(by));
    }

    /**
     * First element matching the locator that is actually displayed.
     * <p>
     * Why not simply {@code findElement}: this site renders some blocks twice (one for desktop, one for
     * the mobile/sticky layout) and hides one copy with CSS. {@code findElement} returns the first match in
     * the DOM, which can be the hidden copy and then fails with "element not interactable".
     */
    public WebElement firstDisplayed(By by) {
        return waitFor(WaitConfig.timeout())
                .withMessage("a displayed element for: " + by)
                .until(d -> d.findElements(by).stream().filter(WebElement::isDisplayed).findFirst().orElse(null));
    }

    /**
     * First displayed element that is also usable: enabled and not styled as disabled.
     * The "add to basket" button is rendered with a {@code -disabled} CSS class until a size is chosen,
     * and the class is the only signal (the DOM attribute stays enabled), so checking the class is required.
     */
    public WebElement firstUsable(By by) {
        return waitFor(WaitConfig.timeout())
                .withMessage("a displayed, enabled element for: " + by)
                .until(d -> d.findElements(by).stream()
                        .filter(WebElement::isDisplayed)
                        .filter(WebElement::isEnabled)
                        .filter(e -> !hasDisabledClass(e))
                        .findFirst()
                        .orElse(null));
    }

    /** Non-blocking: all matches right now. Use for counting or reading, not for waiting. */
    public List<WebElement> findAll(By by) {
        return driver().findElements(by);
    }

    public boolean isDisplayed(By by, Duration timeout) {
        try {
            waitFor(timeout).until(d -> d.findElements(by).stream().anyMatch(WebElement::isDisplayed));
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    public boolean isDisplayed(By by) {
        return isDisplayed(by, WaitConfig.timeout());
    }

    // ------------------------------------------------------------------ acting

    public void click(By by) {
        waitFor(WaitConfig.timeout())
                .withMessage("element to be clickable: " + by)
                .until(ExpectedConditions.elementToBeClickable(by))
                .click();
    }

    /**
     * Click that survives the two most common UI races on this site: an overlay (cookie banner, modal)
     * intercepting the click, and the element being re-rendered between locating and clicking.
     * <p>
     * Recovery is ordered from most to least faithful to a real user:
     * <ol>
     *   <li>native click;</li>
     *   <li>if it was intercepted, close the known overlays that are on screen ({@link OverlayGuard}) and
     *       click natively again, as a user would;</li>
     *   <li>only if that does not help (unknown overlay, re-rendered element) a JavaScript click, which
     *       dispatches the click on the element itself regardless of what is painted on top of it.</li>
     * </ol>
     * The JavaScript click is a last resort, not the default.
     * <p>
     * {@code ElementNotInteractableException} is the parent of {@code ElementClickInterceptedException}, so
     * catching the parent covers both "something covers it" and "it is mid-animation".
     */
    public void safeClick(By by) {
        try {
            click(by);
        } catch (ElementNotInteractableException | StaleElementReferenceException e) {
            log.debug("Native click on {} failed ({}), recovering", by, e.getClass().getSimpleName());
            if (dismissOverlaysAndRetry(by) || retryNativeClick(by)) {
                return;
            }
            jsClick(visible(by));
        }
    }

    /** Same as {@link #safeClick(By)} for an element that was already located (for example one card of a list). */
    public void safeClick(WebElement element) {
        try {
            waitFor(WaitConfig.timeout()).until(ExpectedConditions.elementToBeClickable(element)).click();
        } catch (ElementNotInteractableException | StaleElementReferenceException e) {
            log.debug("Native click failed ({}), recovering", e.getClass().getSimpleName());
            if (e instanceof ElementClickInterceptedException && dismissOverlaysAndRetry(element)) {
                return;
            }
            jsClick(element);
        }
    }

    /**
     * Closes the known overlays and, if one was open, clicks natively again until nothing covers the element
     * any more (a closing modal fades out for a moment).
     *
     * @return true if an overlay was the cause and the retried click went through
     */
    private boolean dismissOverlaysAndRetry(By by) {
        if (!overlays.dismissVisible(driver())) {
            return false;
        }
        try {
            waitFor(WaitConfig.optionalTimeout())
                    .ignoring(ElementClickInterceptedException.class)
                    .withMessage("overlay to stop covering " + by)
                    .until(d -> {
                        d.findElement(by).click();
                        return true;
                    });
            return true;
        } catch (TimeoutException stillCovered) {
            return false;
        }
    }

    /**
     * An element can be displayed and enabled and still refuse the click for a moment: a banner sliding in or
     * out, a menu that is mid-transition. Selenium reports that as "element not interactable". It settles by
     * itself, so the answer is to look again and click again for a short while, not to force the click.
     *
     * @return true if a native click went through once the element had settled
     */
    private boolean retryNativeClick(By by) {
        try {
            waitFor(WaitConfig.optionalTimeout())
                    .ignoring(ElementClickInterceptedException.class, ElementNotInteractableException.class)
                    .withMessage("element to settle: " + by)
                    .until(d -> {
                        d.findElement(by).click();
                        return true;
                    });
            return true;
        } catch (TimeoutException neverSettled) {
            return false;
        }
    }

    private boolean dismissOverlaysAndRetry(WebElement element) {
        if (!overlays.dismissVisible(driver())) {
            return false;
        }
        try {
            waitFor(WaitConfig.optionalTimeout())
                    .ignoring(ElementClickInterceptedException.class)
                    .withMessage("overlay to stop covering the element")
                    .until(d -> {
                        element.click();
                        return true;
                    });
            return true;
        } catch (TimeoutException stillCovered) {
            return false;
        }
    }

    /**
     * Types into an input after clearing it with select-all + delete.
     * {@code WebElement.clear()} changes the value without firing the key events a Vue-controlled input
     * listens to, which leaves the framework's internal state stale and the form validation out of sync.
     * Real keystrokes keep the UI state and the DOM value consistent.
     */
    public void type(By by, String text) {
        WebElement input = visible(by);
        focus(by, input);
        input.sendKeys(Keys.chord(Keys.CONTROL, "a"), Keys.DELETE);
        input.sendKeys(text);
    }

    /**
     * Puts the cursor in an input. A promo or "women / men" modal can open a moment after the page became
     * usable and cover the field, so a native click is tried first (what a user does), then the known overlays
     * are closed and the click repeated, and only if something unknown still covers the field is the focus
     * moved with JavaScript. Keystrokes go to the focused element, so typing works either way.
     */
    private void focus(By by, WebElement input) {
        try {
            input.click();
        } catch (ElementClickInterceptedException e) {
            if (dismissOverlaysAndRetry(by)) {
                return;
            }
            log.debug("{} is covered by an unknown overlay, focusing it with JavaScript", by);
            ((JavascriptExecutor) driver()).executeScript("arguments[0].focus();", driver().findElement(by));
        }
    }

    public void press(By by, Keys key) {
        visible(by).sendKeys(key);
    }

    public String text(By by) {
        return visible(by).getText().trim();
    }

    // ------------------------------------------------------------------ waiting

    /** Waits for any custom condition. The one primitive page objects use for "wait until X". */
    public <T> T waitUntil(String description, ExpectedCondition<T> condition) {
        return waitFor(WaitConfig.timeout()).withMessage(description).until(condition);
    }

    public void waitForUrlContains(String fragment) {
        waitFor(WaitConfig.timeout())
                .withMessage("URL to contain '" + fragment + "'")
                .until(ExpectedConditions.urlContains(fragment));
    }

    public void waitForUrlNotContains(String fragment) {
        waitFor(WaitConfig.timeout())
                .withMessage("URL to stop containing '" + fragment + "'")
                .until(ExpectedConditions.not(ExpectedConditions.urlContains(fragment)));
    }

    /** Waits until nothing matching the locator is displayed. A missing element counts as gone. */
    public void waitUntilGone(By by, Duration timeout) {
        try {
            waitFor(timeout).until(ExpectedConditions.invisibilityOfElementLocated(by));
        } catch (TimeoutException e) {
            log.debug("{} was still visible after {}", by, timeout);
        }
    }

    /**
     * document.readyState is 'interactive' or 'complete'. The driver uses the EAGER page load strategy, so
     * 'complete' (the window load event) can arrive very late on this site and is not required. Necessary but
     * not sufficient on a SPA, so pages also wait for their own landmark.
     */
    public void waitForPageReady() {
        waitFor(WaitConfig.timeout())
                .withMessage("document.readyState to be interactive or complete")
                .until(d -> {
                    Object state = ((JavascriptExecutor) d).executeScript("return document.readyState");
                    return "interactive".equals(state) || "complete".equals(state);
                });
    }

    // ------------------------------------------------------------------ scrolling and JS

    public void scrollIntoView(WebElement element) {
        // block:'center' keeps the element clear of sticky headers that would otherwise cover it and intercept the click.
        ((JavascriptExecutor) driver()).executeScript("arguments[0].scrollIntoView({block:'center'});", element);
    }

    private void jsClick(WebElement element) {
        ((JavascriptExecutor) driver()).executeScript("arguments[0].click();", element);
    }

    private static boolean hasDisabledClass(WebElement element) {
        String css = element.getAttribute("class");
        return css != null && css.toLowerCase().contains("disabled");
    }
}
