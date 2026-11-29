package com.barisdurak.network.support;

import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.ElementNotInteractableException;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.NoSuchSessionException;
import org.openqa.selenium.SessionNotCreatedException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.remote.UnreachableBrowserException;

/**
 * Answers the first question anyone asks about a red test: is this a bug in the product, a broken locator,
 * or just the environment having a bad minute?
 * <p>
 * A stack trace says <i>what</i> threw. The category says what to do next, so a failed run can be triaged in
 * seconds instead of by reading every trace. It is a heuristic over the exception type, written to the
 * evidence folder and the Allure report; it never changes whether a test passes.
 */
public final class FailureClassifier {

    private FailureClassifier() {
    }

    public enum Category {
        ENVIRONMENT("Environment: browser or site did not respond",
                "The browser or the site stopped answering. Re-run before investigating; if it repeats, "
                        + "check the network summary for slow or failing requests."),
        CONDITION_TIMEOUT("Condition not met in time",
                "A wait ran out. The screenshot shows what the page looked like: a slow page, an overlay, "
                        + "or an element that never appeared."),
        LOCATOR("Locator or page structure changed",
                "An element was not in the page. Compare page-source.html with the locator in the page object: "
                        + "the site markup probably changed."),
        UI_STATE("UI timing: overlay or re-render",
                "The page changed between finding an element and using it. Look for a pop-up in the screenshot "
                        + "or a list that was drawn twice."),
        TEST_DATA("Test data problem",
                "The shop did not offer what the test needs (for example no product with a size in stock). "
                        + "Not a product defect."),
        PRODUCT_DEFECT("Possible product defect: an assertion failed",
                "The page loaded and behaved, but a checked value was wrong. Treat as a real bug until the "
                        + "screenshot and the page source show otherwise."),
        UNKNOWN("Unclassified", "No rule matches this exception. Read the stack trace.");

        private final String label;
        private final String hint;

        Category(String label, String hint) {
            this.label = label;
            this.hint = hint;
        }

        public String label() {
            return label;
        }

        public String hint() {
            return hint;
        }
    }

    /** Looks at the exception and then at its causes, and returns the first category that matches. */
    public static Category classify(Throwable failure) {
        for (Throwable t = failure; t != null; t = t.getCause()) {
            Category category = match(t);
            if (category != null) {
                return category;
            }
        }
        return Category.UNKNOWN;
    }

    private static Category match(Throwable t) {
        String message = String.valueOf(t.getMessage());

        if (t instanceof TimeoutException) {
            // ChromeDriver's own message when the browser stops answering, as opposed to one of our waits expiring.
            return message.contains("renderer") ? Category.ENVIRONMENT : Category.CONDITION_TIMEOUT;
        }
        if (t instanceof NoSuchSessionException || t instanceof SessionNotCreatedException
                || t instanceof UnreachableBrowserException) {
            return Category.ENVIRONMENT;
        }
        if (t instanceof NoSuchElementException) {
            return Category.LOCATOR;
        }
        if (t instanceof ElementClickInterceptedException || t instanceof StaleElementReferenceException
                || t instanceof ElementNotInteractableException) {
            return Category.UI_STATE;
        }
        if (t instanceof AssertionError) {
            return message.contains("No product with an available size") ? Category.TEST_DATA : Category.PRODUCT_DEFECT;
        }
        return null;
    }
}
