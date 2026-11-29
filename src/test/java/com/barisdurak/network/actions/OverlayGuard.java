package com.barisdurak.network.actions;

import io.qameta.allure.Allure;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.WebElement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * Reactive handling of pop-ups, banners and modals that cover the page.
 * <p>
 * The naive approach is "after opening the page, wait up to N seconds for the pop-up and close it". That is a
 * guess: a pop-up that opens a second later than the guess breaks the test, and a page without the pop-up
 * pays the full N seconds on every run. This guard works the other way round. A click is tried normally; only
 * when it is intercepted ("Other element would receive the click") does the guard look at which known
 * overlays are on screen, close them and let the caller retry. No guessing, no fixed delay, and an overlay
 * that appears at an unexpected moment is handled at the moment it matters.
 * <p>
 * The guard knows nothing about a specific site. The site's overlays are described by the page layer
 * (see {@code SiteOverlays}) and passed in.
 */
public final class OverlayGuard {

    /**
     * One known overlay.
     *
     * @param name    readable name used in the log and the report
     * @param present locator that matches the overlay while it is on screen
     * @param close   locator of its close or accept button, or {@code null} to close it with the Escape key
     */
    public record Overlay(String name, By present, By close) {
    }

    private static final Logger log = LoggerFactory.getLogger(OverlayGuard.class);

    private final List<Overlay> overlays;

    public OverlayGuard(List<Overlay> overlays) {
        this.overlays = List.copyOf(overlays);
    }

    /** A guard that knows no overlays: every interception falls back to the caller's own recovery. */
    public static OverlayGuard none() {
        return new OverlayGuard(List.of());
    }

    /**
     * Closes every known overlay that is currently displayed.
     *
     * @return true if at least one overlay was dismissed, which tells the caller a retry is worthwhile
     */
    public boolean dismissVisible(WebDriver driver) {
        boolean dismissed = false;
        for (Overlay overlay : overlays) {
            if (isShown(driver, overlay.present())) {
                dismiss(driver, overlay);
                dismissed = true;
            }
        }
        return dismissed;
    }

    private static boolean isShown(WebDriver driver, By by) {
        try {
            return driver.findElements(by).stream().anyMatch(WebElement::isDisplayed);
        } catch (StaleElementReferenceException e) {
            // The overlay was removed while we looked at it: it is gone, which is what we wanted.
            return false;
        }
    }

    private static void dismiss(WebDriver driver, Overlay overlay) {
        log.info("Overlay '{}' is in the way, dismissing it", overlay.name());
        Allure.step("Dismissed overlay: " + overlay.name());

        List<WebElement> closers = overlay.close() == null
                ? List.of()
                : driver.findElements(overlay.close()).stream().filter(WebElement::isDisplayed).toList();

        if (closers.isEmpty()) {
            // No close button: Escape is the keyboard way every well-built modal supports.
            driver.findElement(By.tagName("body")).sendKeys(Keys.ESCAPE);
            return;
        }
        try {
            closers.get(0).click();
        } catch (WebDriverException e) {
            // The close button itself can be mid-animation or re-rendered; the JavaScript click does not care.
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", closers.get(0));
        }
    }
}
