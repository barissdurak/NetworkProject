package com.barisdurak.network.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

import java.util.List;

public class LoginPage extends BasePage {

    // Scoped to the login form: the page also contains the search form and the cookie dialog, which have
    // inputs of their own. A locator that is not scoped would match the wrong field the day markup changes.
    // The "Email" and "Password" name attributes are part of the form contract, far more stable than the
    // generated n-input-id-xxxx ids.
    private static final By EMAIL = By.cssSelector("form#loginWithEmail input[name='Email']");
    private static final By PASSWORD = By.cssSelector("form#loginWithEmail input[name='Password']");
    private static final By SUBMIT = By.id("emailLoginBtn");
    private static final By FIELD_ERRORS = By.cssSelector("form#loginWithEmail span.alert.-error");

    /** True while the browser is still on the login URL, which is how a rejected or incomplete login looks. */
    public boolean isOnLoginUrl() {
        return driver().getCurrentUrl().contains("/customer/login");
    }

    public boolean isDisplayed() {
        return actions.isDisplayed(EMAIL) && actions.isDisplayed(PASSWORD) && actions.isDisplayed(SUBMIT);
    }

    public LoginPage typeEmail(String email) {
        actions.type(EMAIL, email);
        return this;
    }

    public LoginPage typePassword(String password) {
        actions.type(PASSWORD, password);
        return this;
    }

    public LoginPage submit() {
        actions.safeClick(SUBMIT);
        return this;
    }

    /**
     * Messages shown under the form fields after a failed client-side validation.
     * Waits until at least one message is displayed, then returns all of them in on-screen order.
     */
    public List<String> validationErrors() {
        actions.firstDisplayed(FIELD_ERRORS);
        return actions.findAll(FIELD_ERRORS).stream()
                .filter(WebElement::isDisplayed)
                .map(e -> e.getText().trim())
                .toList();
    }

    /** Fills the form, submits it and waits to be redirected away from the login page. */
    public void loginAs(String email, String password) {
        typeEmail(email).typePassword(password).submit();
        actions.waitForUrlNotContains("/customer/login");
    }
}
