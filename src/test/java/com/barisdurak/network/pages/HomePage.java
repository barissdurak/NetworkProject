package com.barisdurak.network.pages;

import com.barisdurak.network.config.TestConfig;
import com.barisdurak.network.config.WaitConfig;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Landing page and the overlays that cover it on a first visit. */
public class HomePage extends BasePage {

    private static final Logger log = LoggerFactory.getLogger(HomePage.class);

    private static final By COOKIE_ACCEPT = By.cssSelector("button#onetrust-accept-btn-handler");
    private static final By COOKIE_BANNER = By.id("onetrust-banner-sdk");

    // "Women / Men" choice modal that can appear on a first visit.
    private static final By GENDER_MODAL = By.cssSelector("div.n-modal__overlay");
    private static final By GENDER_MODAL_CLOSE =
            By.cssSelector(".n-modal__close, button[aria-label='Close'], button[aria-label='Kapat']");

    private static final By MEN_MENU_LINK = By.cssSelector("li.navbar__item[data-code='nw-erkek'] a.navbar__link");

    /**
     * Opens the site and clears the overlays. Both overlays are optional (they depend on cookies and on
     * A/B settings), so each is handled "if present" with a short wait, never the full timeout.
     * Leaving them open would make later clicks fail with "element click intercepted".
     */
    public HomePage open() {
        driver().get(TestConfig.baseUrl());
        actions.waitForPageReady();
        acceptCookiesIfPresent();
        closeGenderModalIfPresent();
        return this;
    }

    private void acceptCookiesIfPresent() {
        if (actions.isDisplayed(COOKIE_ACCEPT, WaitConfig.optionalTimeout())) {
            try {
                actions.safeClick(COOKIE_ACCEPT);
                log.info("Cookie banner accepted");
            } catch (TimeoutException vanished) {
                // Optional UI: the banner can remove itself between "is it there?" and the click.
                log.info("Cookie banner went away by itself");
            }
            // The banner slides out with an animation; wait for it so it cannot swallow the next click.
            actions.waitUntilGone(COOKIE_BANNER, WaitConfig.optionalTimeout());
        } else {
            log.info("No cookie banner, continuing");
        }
    }

    private void closeGenderModalIfPresent() {
        if (!actions.isDisplayed(GENDER_MODAL, WaitConfig.optionalTimeout())) {
            return;
        }
        if (actions.isDisplayed(GENDER_MODAL_CLOSE, WaitConfig.optionalTimeout())) {
            try {
                actions.safeClick(GENDER_MODAL_CLOSE);
            } catch (TimeoutException vanished) {
                // Optional UI: the modal can close itself between "is it there?" and the click.
                log.info("Gender modal went away by itself");
            }
        } else {
            // No close button found: Escape is the keyboard way every well-built modal supports.
            actions.press(By.tagName("body"), Keys.ESCAPE);
        }
        actions.waitUntilGone(GENDER_MODAL, WaitConfig.optionalTimeout());
        log.info("Gender modal closed");
    }

    public void openMenCategory() {
        actions.safeClick(MEN_MENU_LINK);
        actions.waitForUrlContains("erkek");
        actions.waitForPageReady();
    }
}
