package com.barisdurak.network.support;

import com.barisdurak.network.driver.DriverFactory;
import com.barisdurak.network.driver.DriverManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.api.extension.ExtendWith;
import org.openqa.selenium.WebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Base class of every UI test: one fresh browser per test.
 * <p>
 * A new browser for each test costs a few seconds but guarantees isolation: cookies, basket contents and
 * login state never leak from one test into the next, so test order does not matter and tests can run in
 * parallel. Shared browsers are faster, and are also the number one source of "passes alone, fails in the
 * suite" flakiness.
 */
@ExtendWith(FailureEvidenceExtension.class)
public abstract class BaseTest {

    private static final Logger log = LoggerFactory.getLogger(BaseTest.class);

    @BeforeEach
    void startBrowser(TestInfo testInfo) {
        log.info("START {}", testInfo.getDisplayName());
        Steps.clearTrail();
        WebDriver driver = DriverFactory.createDriver();
        DriverManager.setDriver(driver);
        ReportMetadata.writeOnce(driver);
    }

    /**
     * Runs after {@link FailureEvidenceExtension} has taken its screenshot (the exception handler fires first),
     * and always quits the browser so a failed test cannot leave Chrome processes behind.
     */
    @AfterEach
    void stopBrowser(TestInfo testInfo) {
        DriverManager.quitDriver();
        log.info("END   {}", testInfo.getDisplayName());
    }
}
