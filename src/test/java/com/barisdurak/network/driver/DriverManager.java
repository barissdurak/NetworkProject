package com.barisdurak.network.driver;

import org.openqa.selenium.WebDriver;

/**
 * Holds the WebDriver of the current thread.
 * <p>
 * A WebDriver instance is not thread-safe. A static field would make parallel tests drive the same
 * browser and corrupt each other, so each thread (= each running test) gets its own instance through a
 * ThreadLocal. This is what makes {@code junit.jupiter.execution.parallel.enabled=true} safe.
 */
public final class DriverManager {

    private static final ThreadLocal<WebDriver> DRIVER = new ThreadLocal<>();

    private DriverManager() {
    }

    public static void setDriver(WebDriver driver) {
        DRIVER.set(driver);
    }

    public static WebDriver getDriver() {
        WebDriver driver = DRIVER.get();
        if (driver == null) {
            throw new IllegalStateException("No WebDriver on this thread. Did the test extend BaseTest?");
        }
        return driver;
    }

    /** True when a browser is running on this thread. Lets cleanup code check without throwing. */
    public static boolean hasDriver() {
        return DRIVER.get() != null;
    }

    public static void quitDriver() {
        WebDriver driver = DRIVER.get();
        if (driver != null) {
            try {
                driver.quit();
            } finally {
                // remove() rather than set(null): thread pools reuse threads, a stale entry would leak.
                DRIVER.remove();
            }
        }
    }
}
