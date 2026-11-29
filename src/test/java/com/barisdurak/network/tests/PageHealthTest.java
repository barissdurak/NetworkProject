package com.barisdurak.network.tests;

import com.barisdurak.network.config.TestConfig;
import com.barisdurak.network.pages.HomePage;
import com.barisdurak.network.pages.ProductListPage;
import com.barisdurak.network.support.BaseTest;
import com.barisdurak.network.support.PageHealth;
import com.barisdurak.network.support.Steps;
import io.qameta.allure.Allure;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Non-functional checks that ride on the same browser session as a functional test: a page can look right and
 * still be quietly broken underneath (a failing request, a script error, a page that takes ten seconds to
 * become interactive). These tests make that visible.
 * <p>
 * Tagged {@code quality}, not {@code smoke}: they judge the live site's own health, so they run on demand and
 * on the schedule rather than blocking every push.
 */
@Epic("Quality")
@Feature("Page health")
class PageHealthTest extends BaseTest {

    private final HomePage home = new HomePage();
    private final ProductListPage productList = new ProductListPage();

    @Test
    @Tag("quality")
    @DisplayName("The homepage has no failed first-party requests or console errors and becomes interactive in time")
    void homepageIsHealthy() {
        Steps.run("Open the homepage", home::open);
        assertHealthy("homepage");
    }

    @Test
    @Tag("quality")
    @DisplayName("The men's category page has no failed first-party requests or console errors and becomes interactive in time")
    void categoryPageIsHealthy() {
        Steps.run("Open the homepage", home::open);
        Steps.run("Open the men's category", () -> {
            home.openMenCategory();
            productList.waitUntilLoaded();
        });
        assertHealthy("men's category page");
    }

    /** Soft assertions: one run reports every problem on the page, not only the first. */
    private void assertHealthy(String page) {
        PageHealth.Report report = PageHealth.inspect();
        Allure.addAttachment("Page health: " + page, "text/plain", report.describe());

        SoftAssertions.assertSoftly(soft -> {
            soft.assertThat(report.failedRequests())
                    .as("first-party requests that failed on the %s", page)
                    .isEmpty();
            soft.assertThat(report.consoleErrors())
                    .as("first-party console errors on the %s", page)
                    .isEmpty();
            soft.assertThat(report.domContentLoadedMs())
                    .as("DOMContentLoaded of the %s in ms (budget %d)", page, TestConfig.domBudgetMs())
                    .isBetween(1L, TestConfig.domBudgetMs());
        });
    }
}
