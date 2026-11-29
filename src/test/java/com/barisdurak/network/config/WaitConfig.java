package com.barisdurak.network.config;

import java.time.Duration;

/**
 * Central timing policy. Every wait in the framework reads from here, so one -D flag retunes the
 * whole suite (for example a slow staging environment) and no number is hidden inside a page object.
 */
public final class WaitConfig {

    private WaitConfig() {
    }

    /** Upper bound for a condition the user is entitled to expect (page loads, results, basket updates). */
    public static Duration timeout() {
        return Duration.ofSeconds(Long.getLong("timeout", 15));
    }

    /**
     * Upper bound for UI that may legitimately never appear, such as the cookie banner or a promo modal.
     * Kept short on purpose: waiting the full timeout for something optional would slow every run.
     */
    public static Duration optionalTimeout() {
        return Duration.ofSeconds(Long.getLong("optionalTimeout", 3));
    }

    /** How often a condition is re-checked. Short enough to feel instant, long enough not to hammer the DOM. */
    public static Duration polling() {
        return Duration.ofMillis(250);
    }

    /** Page load limit, so a hung navigation fails loudly instead of blocking the run. */
    public static Duration pageLoadTimeout() {
        return Duration.ofSeconds(Long.getLong("pageLoadTimeout", 60));
    }
}
