package com.barisdurak.network.support;

import com.barisdurak.network.driver.DriverManager;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.logging.LogEntry;
import org.openqa.selenium.logging.LogType;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

/**
 * Reads the signals a user never sees but a quality engineer should: did the page's own requests succeed, did
 * its own scripts raise errors, how long did it take to become interactive.
 * <p>
 * Only <b>first-party</b> traffic is judged. A live shop loads dozens of third-party scripts (analytics,
 * consent, chat) that fail now and then for reasons no test of this site can fix, so failing a run for them
 * would be noise. Everything is read through the browser's standard Performance API and console log, with no
 * proxy and no DevTools protocol, so it works the same in any Chromium version.
 */
public final class PageHealth {

    // Resource Timing exposes the HTTP status of each request (responseStatus); Navigation Timing says when
    // the document became interactive.
    private static final String SCRIPT = """
            const own = performance.getEntriesByType('resource').filter(e => e.name.startsWith(location.origin));
            const failed = own.filter(e => e.responseStatus >= 400).map(e => e.responseStatus + ' ' + e.name);
            const nav = performance.getEntriesByType('navigation')[0];
            return {
                ownRequests: own.length,
                failed: failed,
                domContentLoadedMs: nav ? Math.round(nav.domContentLoadedEventEnd) : -1
            };
            """;

    private PageHealth() {
    }

    /**
     * @param ownRequests         how many first-party requests the page made
     * @param failedRequests      first-party requests that answered with HTTP 4xx or 5xx
     * @param consoleErrors       severe browser console messages that came from the site's own origin
     * @param domContentLoadedMs  when the document became interactive, in ms since navigation start (-1 unknown)
     */
    public record Report(int ownRequests, List<String> failedRequests, List<String> consoleErrors,
                         long domContentLoadedMs) {

        /** Plain-text form for the report attachment. */
        public String describe() {
            StringBuilder out = new StringBuilder();
            out.append("First-party requests: ").append(ownRequests).append(System.lineSeparator());
            out.append("DOMContentLoaded: ").append(domContentLoadedMs).append(" ms").append(System.lineSeparator());
            out.append("Failed first-party requests: ").append(failedRequests.size()).append(System.lineSeparator());
            failedRequests.forEach(line -> out.append("  ").append(line).append(System.lineSeparator()));
            out.append("First-party console errors: ").append(consoleErrors.size()).append(System.lineSeparator());
            consoleErrors.forEach(line -> out.append("  ").append(line).append(System.lineSeparator()));
            return out.toString();
        }
    }

    /** Inspects the page the browser is on right now. */
    @SuppressWarnings("unchecked")
    public static Report inspect() {
        WebDriver driver = DriverManager.getDriver();
        Map<String, Object> data = (Map<String, Object>) ((JavascriptExecutor) driver).executeScript(SCRIPT);

        List<String> failed = ((List<Object>) data.get("failed")).stream().map(String::valueOf).toList();
        long domContentLoaded = ((Number) data.get("domContentLoadedMs")).longValue();
        int ownRequests = ((Number) data.get("ownRequests")).intValue();

        URI current = URI.create(driver.getCurrentUrl());
        String origin = current.getScheme() + "://" + current.getHost();
        return new Report(ownRequests, failed, consoleErrors(driver, origin), domContentLoaded);
    }

    private static List<String> consoleErrors(WebDriver driver, String origin) {
        try {
            // Chrome starts each console message with the URL of the script or request that caused it.
            return driver.manage().logs().get(LogType.BROWSER).getAll().stream()
                    .filter(entry -> entry.getLevel().intValue() >= Level.SEVERE.intValue())
                    .map(LogEntry::getMessage)
                    .filter(message -> message.startsWith(origin))
                    .toList();
        } catch (RuntimeException e) {
            // Only Chromium exposes the console through the log API. On other browsers this check is skipped
            // rather than failed; the failed-request and timing checks still apply.
            return List.of();
        }
    }
}
