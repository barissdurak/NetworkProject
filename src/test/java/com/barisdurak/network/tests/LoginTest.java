package com.barisdurak.network.tests;

import com.barisdurak.network.config.TestConfig;
import com.barisdurak.network.flows.ShoppingFlow;
import com.barisdurak.network.pages.Header;
import com.barisdurak.network.pages.HomePage;
import com.barisdurak.network.pages.LoginPage;
import com.barisdurak.network.support.BaseTest;
import com.barisdurak.network.support.Steps;
import com.barisdurak.network.support.Text;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Epic("Account")
@Feature("Login")
class LoginTest extends BaseTest {

    private final HomePage home = new HomePage();
    private final Header header = new Header();
    private final LoginPage loginPage = new LoginPage();

    /**
     * Needs no account, so it runs everywhere (including pull requests without secrets). It also avoids
     * sending any credentials to a live production site: client-side validation is verified by submitting
     * an empty form.
     */
    @Test
    @Tag("smoke")
    @DisplayName("Submitting an empty login form shows a message for each required field")
    void emptyFormShowsValidationErrors() {
        Steps.run("Open the login page", () -> {
            home.open();
            header.goToLogin();
        });
        assertThat(loginPage.isDisplayed()).as("login form is visible").isTrue();

        Steps.run("Submit the form without typing anything", loginPage::submit);

        List<String> errors = loginPage.validationErrors().stream().map(Text::normalise).toList();
        assertThat(errors).containsExactly(
                Text.normalise("Lütfen e-posta adresi giriniz"),
                Text.normalise("Lütfen şifrenizi giriniz"));
    }

    @Test
    @Tag("regression")
    @DisplayName("A registered user can log in")
    void registeredUserCanLogIn() {
        // Skipped (not failed) when no account is configured, so forks and PRs stay green and honest.
        Assumptions.assumeTrue(TestConfig.hasCredentials(),
                "No test account configured (set TEST_USERNAME / TEST_PASSWORD)");

        new ShoppingFlow()
                .openHomepage()
                .loginAs(TestConfig.username(), TestConfig.password());

        assertThat(loginPage.isOnLoginUrl())
                .as("user is still on the login page")
                .isFalse();
    }
}
