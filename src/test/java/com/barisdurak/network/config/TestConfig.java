package com.barisdurak.network.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Random;

/**
 * Single place that reads runtime settings. Every value can be overridden with a -D system property
 * (so a CI job or a developer can change behaviour without touching code), and credentials can also
 * come from environment variables, which is how CI secrets are delivered.
 */
public final class TestConfig {

    private static final Logger log = LoggerFactory.getLogger(TestConfig.class);

    private TestConfig() {
    }

    /** Target environment. Always ends with "/" so callers can append a relative path safely. */
    public static String baseUrl() {
        String url = System.getProperty("baseUrl", "https://www.network.com.tr/");
        return url.endsWith("/") ? url : url + "/";
    }

    /**
     * Headless runs are required on CI (no display). Locally we default to a visible browser because
     * watching the run is the fastest way to debug a locator.
     */
    public static boolean headless() {
        return Boolean.parseBoolean(System.getProperty("headless", "false"));
    }

    /** Browser to drive: {@code chrome} (default) or {@code firefox}. Select with -Dbrowser=firefox. */
    public static String browser() {
        return System.getProperty("browser", "chrome").trim().toLowerCase(java.util.Locale.ROOT);
    }

    /**
     * Address of a Selenium Grid or a standalone browser container (for example http://localhost:4444), or
     * {@code null} to start the browser on this machine. Set with -DremoteUrl=... or SELENIUM_REMOTE_URL.
     */
    public static String remoteUrl() {
        String value = read("remoteUrl", "SELENIUM_REMOTE_URL");
        return isSet(value) ? value.trim() : null;
    }

    /**
     * Pause in milliseconds after every step, so a person can follow the run on screen. Off by default (0).
     * Meant for demos and for watching a test while writing it: {@code -DslowMo=1500}.
     */
    public static long slowMoMs() {
        return Math.max(0L, Long.getLong("slowMo", 0L));
    }

    /**
     * Upper bound, in milliseconds, for the browser's DOMContentLoaded milestone in the page-health tests.
     * Deliberately generous: it exists to catch a page that has become several times slower, not to
     * police normal variation on a live site. Tighten it with -DdomBudgetMs=... for a stricter run.
     */
    public static long domBudgetMs() {
        return Long.getLong("domBudgetMs", 10_000L);
    }

    /**
     * Tests that need an account call this first and skip themselves (JUnit assumption) when it is
     * false, so a fork or a pull request without secrets still gets a green, meaningful run.
     */
    public static boolean hasCredentials() {
        return isSet(read("username", "TEST_USERNAME")) && isSet(read("password", "TEST_PASSWORD"));
    }

    /** Test account e-mail. Never hard-code credentials: pass -Dusername=... or set TEST_USERNAME. */
    public static String username() {
        return required("username", "TEST_USERNAME");
    }

    /** Test account password. Never hard-code credentials: pass -Dpassword=... or set TEST_PASSWORD. */
    public static String password() {
        return required("password", "TEST_PASSWORD");
    }

    /**
     * Some scenarios pick a random product so the suite does not depend on one SKU that may sell out.
     * Randomness makes failures hard to reproduce, so the seed is always logged: re-run the exact same
     * selection with -Dseed=&lt;value&gt;.
     */
    public static Random newRandom() {
        long seed = Long.getLong("seed", System.nanoTime());
        log.info("Random seed = {} (re-run with -Dseed={} to reproduce)", seed, seed);
        return new Random(seed);
    }

    private static String required(String systemProperty, String environmentVariable) {
        String value = read(systemProperty, environmentVariable);
        if (!isSet(value)) {
            throw new IllegalStateException("Missing credentials. Provide -D" + systemProperty
                    + "=<value> or set the " + environmentVariable + " environment variable.");
        }
        return value;
    }

    private static String read(String systemProperty, String environmentVariable) {
        String value = System.getProperty(systemProperty);
        return isSet(value) ? value : System.getenv(environmentVariable);
    }

    private static boolean isSet(String value) {
        return value != null && !value.isBlank();
    }
}
