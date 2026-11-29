package com.barisdurak.network.support;

import com.barisdurak.network.driver.DriverManager;
import io.qameta.allure.Allure;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.TestExecutionExceptionHandler;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.logging.LogEntry;
import org.openqa.selenium.logging.LogType;
import org.opentest4j.TestAbortedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Collects evidence at the moment a test fails: screenshot, page source, URL and browser console errors.
 * They are written to {@code target/evidence/<test>/} and attached to the Allure report.
 * <p>
 * Why a {@link TestExecutionExceptionHandler} and not JUnit's more obvious {@code TestWatcher}:
 * {@code TestWatcher.testFailed} is called <i>after</i> the {@code @AfterEach} methods, and our teardown
 * quits the browser. By then there is nothing left to photograph. The exception handler runs immediately
 * when the test method throws, while the browser is still open on the failing page.
 * <p>
 * Only failures are captured. Passing tests produce no files, so the evidence folder stays small and
 * every file in it means something.
 */
public class FailureEvidenceExtension implements TestExecutionExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(FailureEvidenceExtension.class);
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    @Override
    public void handleTestExecutionException(ExtensionContext context, Throwable throwable) throws Throwable {
        // A failed assumption (for example "no credentials, skip") is a skip, not a failure: nothing to document.
        if (!(throwable instanceof TestAbortedException) && DriverManager.hasDriver()) {
            try {
                capture(context, DriverManager.getDriver(), throwable);
            } catch (Exception e) {
                // Evidence is best effort. It must never replace the real failure with a different exception.
                log.warn("Could not capture failure evidence: {}", e.toString());
            }
        }
        throw throwable;
    }

    // Runs inside the page. Resource Timing lists every request the page made, with its HTTP status and duration,
    // and Navigation Timing says how far loading got: together they show whether the site or the test was slow.
    private static final String NETWORK_SCRIPT = """
            const entries = performance.getEntriesByType('resource');
            const failed = entries.filter(e => e.responseStatus >= 400).map(e => e.responseStatus + ' ' + e.name);
            const slowest = entries.slice().sort((a, b) => b.duration - a.duration).slice(0, 5)
                .map(e => Math.round(e.duration) + ' ms  ' + e.name);
            const nav = performance.getEntriesByType('navigation')[0];
            return {
                requests: entries.length,
                failed: failed,
                slowest: slowest,
                domContentLoadedMs: nav ? Math.round(nav.domContentLoadedEventEnd) : -1,
                loadMs: nav ? Math.round(nav.loadEventEnd) : -1
            };
            """;

    private void capture(ExtensionContext context, WebDriver driver, Throwable failure) throws Exception {
        String name = context.getRequiredTestClass().getSimpleName() + "_" + sanitize(context.getDisplayName());
        Path dir = Path.of(System.getProperty("user.dir"), "target", "evidence", name + "_" + LocalDateTime.now().format(STAMP));
        Files.createDirectories(dir);

        byte[] png = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
        Files.write(dir.resolve("screenshot.png"), png);

        String source = driver.getPageSource();
        Files.writeString(dir.resolve("page-source.html"), source, StandardCharsets.UTF_8);

        String console = browserConsole(driver);
        Files.writeString(dir.resolve("browser-console.log"), console, StandardCharsets.UTF_8);

        String url = driver.getCurrentUrl();
        Files.writeString(dir.resolve("url.txt"), url, StandardCharsets.UTF_8);

        FailureClassifier.Category category = FailureClassifier.classify(failure);
        String analysis = "Likely cause: " + category.label() + System.lineSeparator()
                + category.hint() + System.lineSeparator() + System.lineSeparator()
                + "Exception: " + failure.getClass().getSimpleName() + System.lineSeparator()
                + firstLine(failure.getMessage());
        Files.writeString(dir.resolve("analysis.txt"), analysis, StandardCharsets.UTF_8);

        String network = networkSummary(driver);
        Files.writeString(dir.resolve("network-summary.txt"), network, StandardCharsets.UTF_8);

        String steps = Steps.trail();
        Files.writeString(dir.resolve("steps.txt"), steps, StandardCharsets.UTF_8);

        Allure.addAttachment("Failure analysis", "text/plain", analysis);
        Allure.addAttachment("Steps before the failure", "text/plain", steps);
        Allure.addAttachment("Network and page timing", "text/plain", network);
        Allure.addAttachment("Screenshot at failure", "image/png", new ByteArrayInputStream(png), "png");
        Allure.addAttachment("Page URL", "text/plain", url);
        Allure.addAttachment("Browser console", "text/plain", console.isEmpty() ? "(empty)" : console);
        Allure.addAttachment("Page source", "text/html", source);

        log.error("Likely cause: {}", category.label());
        log.error("Failure evidence saved to {}", dir.toAbsolutePath());
    }

    /** Console messages of the page. Only Chromium exposes them through the log API; Firefox does not. */
    private static String browserConsole(WebDriver driver) {
        try {
            return driver.manage().logs().get(LogType.BROWSER).getAll().stream()
                    .map((LogEntry e) -> e.getLevel() + " " + e.getMessage())
                    .collect(Collectors.joining(System.lineSeparator()));
        } catch (RuntimeException e) {
            return "(the browser console is not available for this browser)";
        }
    }

    /** Failed requests, the slowest requests and page load milestones, read from the browser's Performance API. */
    @SuppressWarnings("unchecked")
    private static String networkSummary(WebDriver driver) {
        try {
            Map<String, Object> data = (Map<String, Object>) ((JavascriptExecutor) driver).executeScript(NETWORK_SCRIPT);
            List<Object> failed = (List<Object>) data.get("failed");
            List<Object> slowest = (List<Object>) data.get("slowest");
            StringBuilder out = new StringBuilder();
            out.append("Requests made: ").append(data.get("requests")).append(System.lineSeparator());
            out.append("DOMContentLoaded at ").append(data.get("domContentLoadedMs")).append(" ms, load event at ")
                    .append(data.get("loadMs")).append(" ms (0 or -1 means it had not happened yet)")
                    .append(System.lineSeparator()).append(System.lineSeparator());
            out.append("Requests that failed (HTTP 4xx/5xx): ").append(failed.size()).append(System.lineSeparator());
            failed.forEach(line -> out.append("  ").append(line).append(System.lineSeparator()));
            out.append(System.lineSeparator()).append("Slowest requests:").append(System.lineSeparator());
            slowest.forEach(line -> out.append("  ").append(line).append(System.lineSeparator()));
            return out.toString();
        } catch (RuntimeException e) {
            return "(network summary not available: " + firstLine(e.getMessage()) + ")";
        }
    }

    /** Selenium messages carry driver and capability details after the first line; the first line is the reason. */
    private static String firstLine(String text) {
        if (text == null || text.isBlank()) {
            return "(no message)";
        }
        int end = text.indexOf('\n');
        return (end < 0 ? text : text.substring(0, end)).trim();
    }

    /** Display names of parameterized tests contain quotes and spaces: make them safe to use in a folder name. */
    private static String sanitize(String text) {
        String cleaned = text.replaceAll("[^A-Za-z0-9]+", "_");
        return cleaned.length() > 60 ? cleaned.substring(0, 60) : cleaned;
    }
}
