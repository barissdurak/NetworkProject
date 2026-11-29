package com.barisdurak.network.support;

import com.barisdurak.network.support.FailureClassifier.Category;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The classifier decides what a failed run tells the reader to do next, so its rules are tested like any other
 * logic: no browser, runs in milliseconds.
 */
@Tag("unit")
class FailureClassifierTest {

    static Stream<Arguments> cases() {
        return Stream.of(
                Arguments.of("browser stopped answering",
                        new TimeoutException("timeout: Timed out receiving message from renderer: 60.000"),
                        Category.ENVIRONMENT),
                Arguments.of("one of our waits ran out",
                        new TimeoutException("Expected condition failed: waiting for element to be visible"),
                        Category.CONDITION_TIMEOUT),
                Arguments.of("element missing from the page",
                        new NoSuchElementException("no such element: Unable to locate element"),
                        Category.LOCATOR),
                Arguments.of("overlay covered the target",
                        new ElementClickInterceptedException("element click intercepted"),
                        Category.UI_STATE),
                Arguments.of("element replaced by a re-render",
                        new StaleElementReferenceException("stale element reference"),
                        Category.UI_STATE),
                Arguments.of("a checked value was wrong",
                        new AssertionError("expected 3 but was 5"),
                        Category.PRODUCT_DEFECT),
                Arguments.of("the shop had nothing in stock",
                        new AssertionError("No product with an available size found after 5 attempts."),
                        Category.TEST_DATA),
                Arguments.of("the cause is wrapped in another exception",
                        new RuntimeException("step failed", new NoSuchElementException("no such element")),
                        Category.LOCATOR),
                Arguments.of("nothing matches",
                        new IllegalStateException("something else"),
                        Category.UNKNOWN));
    }

    @ParameterizedTest(name = "{0} is classified as {2}")
    @MethodSource("cases")
    void classifiesFailureByCause(String description, Throwable failure, Category expected) {
        assertThat(FailureClassifier.classify(failure)).isEqualTo(expected);
    }

    @ParameterizedTest(name = "{0} has a label and a hint")
    @MethodSource("allCategories")
    void everyCategoryExplainsItself(Category category) {
        assertThat(category.label()).isNotBlank();
        assertThat(category.hint()).isNotBlank();
    }

    static Stream<Category> allCategories() {
        return Stream.of(Category.values());
    }
}
