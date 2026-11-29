package com.barisdurak.network.support;

import com.barisdurak.network.config.TestConfig;
import org.openqa.selenium.Capabilities;
import org.openqa.selenium.HasCapabilities;
import org.openqa.selenium.WebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Writes the two small files that turn a plain Allure report into a readable one:
 * <ul>
 *   <li>{@code environment.properties}: which browser, version, OS and target the results came from, shown on
 *       the report's overview page;</li>
 *   <li>{@code categories.json}: groups failed tests by cause (environment, locator, product defect ...), the
 *       same split {@link FailureClassifier} uses for a single failure.</li>
 * </ul>
 * Written once per run, when the first browser has started and its version is known.
 */
public final class ReportMetadata {

    private static final Logger log = LoggerFactory.getLogger(ReportMetadata.class);
    private static final AtomicBoolean WRITTEN = new AtomicBoolean(false);

    // Allure assigns a result to the first category that matches. "(?s)" lets "." cross the line breaks that
    // Selenium puts into exception messages.
    private static final String CATEGORIES = """
            [
              {
                "name": "Environment: browser or site did not respond",
                "matchedStatuses": ["broken"],
                "messageRegex": "(?s).*(Timed out receiving message from renderer|DevToolsActivePort|invalid session id|chrome not reachable).*"
              },
              {
                "name": "Locator or page structure changed",
                "matchedStatuses": ["broken"],
                "messageRegex": "(?s).*no such element.*"
              },
              {
                "name": "UI timing: overlay or re-render",
                "matchedStatuses": ["broken"],
                "messageRegex": "(?s).*(element click intercepted|stale element reference|element not interactable).*"
              },
              {
                "name": "Condition not met in time",
                "matchedStatuses": ["broken"],
                "messageRegex": "(?s).*(Expected condition failed|Timed out|timeout).*"
              },
              {
                "name": "Possible product defect: an assertion failed",
                "matchedStatuses": ["failed"]
              }
            ]
            """;

    private ReportMetadata() {
    }

    public static void writeOnce(WebDriver driver) {
        if (!WRITTEN.compareAndSet(false, true)) {
            return;
        }
        try {
            Path dir = Path.of(System.getProperty("allure.results.directory", "target/allure-results"));
            Files.createDirectories(dir);
            Files.writeString(dir.resolve("categories.json"), CATEGORIES, StandardCharsets.UTF_8);
            writeEnvironment(dir.resolve("environment.properties"), driver);
        } catch (IOException | RuntimeException e) {
            // Report decoration is best effort and must never fail a test run.
            log.warn("Could not write report metadata: {}", e.toString());
        }
    }

    private static void writeEnvironment(Path file, WebDriver driver) throws IOException {
        Properties env = new Properties();
        env.setProperty("Target", TestConfig.baseUrl());
        env.setProperty("Headless", String.valueOf(TestConfig.headless()));
        env.setProperty("Java", System.getProperty("java.version", "unknown"));
        env.setProperty("OS", System.getProperty("os.name", "unknown"));
        if (driver instanceof HasCapabilities hasCapabilities) {
            Capabilities caps = hasCapabilities.getCapabilities();
            env.setProperty("Browser", String.valueOf(caps.getBrowserName()));
            env.setProperty("Browser.version", String.valueOf(caps.getBrowserVersion()));
        }
        try (Writer out = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            env.store(out, "Test environment");
        }
    }
}
