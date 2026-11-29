package com.barisdurak.network.support;

import io.qameta.allure.Allure;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * Runs a named step: it is logged to the console and recorded as a nested step in the Allure report,
 * so a failing test shows exactly which business step it died in instead of a bare stack trace.
 * <p>
 * Allure's own {@code @Step} annotation needs an AspectJ agent on the test JVM. Wrapping the action
 * explicitly achieves the same report without adding a bytecode-weaving dependency to the build.
 * <p>
 * Every step is also remembered, with its duration and outcome, for the current test. When the test fails,
 * {@link FailureEvidenceExtension} writes that list next to the screenshot, so the evidence folder alone
 * tells the story: which steps passed, how long they took, and which one broke.
 */
public final class Steps {

    private static final Logger log = LoggerFactory.getLogger(Steps.class);

    // One list per running test (and so per thread), which keeps parallel runs from mixing their steps.
    private static final ThreadLocal<List<String>> TRAIL = ThreadLocal.withInitial(ArrayList::new);

    private Steps() {
    }

    public static void run(String title, Runnable action) {
        log.info("STEP  {}", title);
        long start = System.nanoTime();
        String outcome = "FAILED";
        try {
            Allure.step(title, () -> {
                action.run();
            });
            outcome = "ok";
        } finally {
            long millis = (System.nanoTime() - start) / 1_000_000;
            TRAIL.get().add(String.format("%-7s %6d ms  %s", outcome, millis, title));
        }
        // Reached only when the step succeeded. After the trail is written, so the pause never skews step durations.
        SlowMotion.pause();
    }

    /** The steps run so far in the current test, one line each. */
    public static String trail() {
        List<String> steps = TRAIL.get();
        return steps.isEmpty() ? "(no steps recorded)" : String.join(System.lineSeparator(), steps);
    }

    /** Forgets the steps of the previous test. Called before each test starts. */
    public static void clearTrail() {
        TRAIL.remove();
    }
}
