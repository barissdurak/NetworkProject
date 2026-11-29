package com.barisdurak.network.pages;

import com.barisdurak.network.actions.ElementActions;
import com.barisdurak.network.driver.DriverManager;
import org.openqa.selenium.WebDriver;

/**
 * Parent of all page objects.
 * <p>
 * A page object owns the <i>locators</i> and the <i>how</i> of one area of the site. Tests and flows only
 * say <i>what</i> they want (add to basket, search), so when the site changes a CSS class only the page
 * object changes, not every test. Page objects deliberately contain no assertions: they report state
 * (names, counts, messages) and the test decides whether that state is correct.
 */
public abstract class BasePage {

    protected final ElementActions actions = new ElementActions(SiteOverlays.guard());

    protected WebDriver driver() {
        return DriverManager.getDriver();
    }
}
