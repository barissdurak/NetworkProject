package com.barisdurak.network.support;

import com.barisdurak.network.config.TestConfig;

/**
 * Opt-in pacing for people watching a run: {@code -DslowMo=1500} pauses 1.5 seconds after every step so the
 * page can be read before the test moves on. With the default (0) it does nothing.
 * <p>
 * This is the one place in the suite that sleeps for a fixed time, on purpose, and it is not a wait: the test
 * never depends on it for correctness, it only slows a demo down for human eyes. The architecture test that
 * forbids {@code Thread.sleep} exempts this class by name, so any other sleep still fails the build.
 */
final class SlowMotion {

    private SlowMotion() {
    }

    static void pause() {
        long millis = TestConfig.slowMoMs();
        if (millis <= 0) {
            return;
        }
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
