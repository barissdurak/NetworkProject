package com.barisdurak.network.pages;

import com.barisdurak.network.actions.OverlayGuard;
import com.barisdurak.network.actions.OverlayGuard.Overlay;
import org.openqa.selenium.By;

import java.util.List;

/**
 * The pop-ups, banners and modals network.com.tr can put on top of a page. Like every other locator in the
 * suite they live in the page layer; the generic {@link OverlayGuard} only knows how to dismiss them.
 */
public final class SiteOverlays {

    private SiteOverlays() {
    }

    private static final Overlay COOKIE_BANNER = new Overlay(
            "cookie banner",
            By.id("onetrust-banner-sdk"),
            By.cssSelector("button#onetrust-accept-btn-handler"));

    // "Women / Men" choice modal that can open a moment after the page became usable.
    private static final Overlay GENDER_MODAL = new Overlay(
            "women / men modal",
            By.cssSelector("div.n-modal__overlay"),
            By.cssSelector(".n-modal__close, button[aria-label='Close'], button[aria-label='Kapat']"));

    public static OverlayGuard guard() {
        return new OverlayGuard(List.of(COOKIE_BANNER, GENDER_MODAL));
    }
}
