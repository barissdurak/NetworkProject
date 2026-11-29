package com.barisdurak.network.driver;

import com.barisdurak.network.config.TestConfig;
import com.barisdurak.network.config.WaitConfig;
import org.openqa.selenium.Capabilities;
import org.openqa.selenium.PageLoadStrategy;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeDriverService;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.logging.LogType;
import org.openqa.selenium.logging.LoggingPreferences;
import org.openqa.selenium.remote.RemoteWebDriver;

import java.io.File;
import java.net.MalformedURLException;
import java.net.URI;
import java.util.logging.Level;

/**
 * The only place that knows which browser runs and where. Everything above this class sees a plain
 * {@link WebDriver}, so tests are identical on Chrome, on Firefox, on a laptop and on a Selenium Grid.
 * <p>
 * {@code -Dbrowser=chrome|firefox} picks the browser (Selenium Manager downloads the matching driver binary);
 * {@code -DremoteUrl=http://host:4444} sends the session to a Grid or a browser container instead of starting
 * a local process.
 */
public final class DriverFactory {

    private DriverFactory() {
    }

    public static WebDriver createDriver() {
        String browser = TestConfig.browser();
        String remote = TestConfig.remoteUrl();

        WebDriver driver = switch (browser) {
            case "chrome" -> remote == null
                    ? new ChromeDriver(driverService(), chromeOptions())
                    : remote(remote, chromeOptions());
            case "firefox" -> remote == null
                    ? new FirefoxDriver(firefoxOptions())
                    : remote(remote, firefoxOptions());
            default -> throw new IllegalArgumentException(
                    "Unsupported browser '" + browser + "'. Use -Dbrowser=chrome or -Dbrowser=firefox.");
        };

        // Implicit waits are deliberately NOT set. Mixing implicit and explicit waits produces timeouts that
        // add up in unpredictable ways. All waiting is explicit and condition based: see ElementActions.
        driver.manage().timeouts().pageLoadTimeout(WaitConfig.pageLoadTimeout());
        return driver;
    }

    private static WebDriver remote(String address, Capabilities options) {
        try {
            return new RemoteWebDriver(URI.create(address).toURL(), options);
        } catch (MalformedURLException | IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid remote address '" + address
                    + "'. Expected something like http://localhost:4444", e);
        }
    }

    private static ChromeOptions chromeOptions() {
        ChromeOptions options = new ChromeOptions();

        // A fixed viewport instead of --start-maximized. The site is responsive and renders different
        // markup per breakpoint, so the same size everywhere (laptop, CI) means the same DOM everywhere.
        // --start-maximized is also ignored by headless Chrome, which would silently fall back to a small
        // default window and break desktop locators on CI only.
        options.addArguments("--window-size=1920,1080");

        if (TestConfig.headless()) {
            // "new" headless shares the full browser code path, so it behaves like the headed browser.
            options.addArguments("--headless=new");
        }

        options.addArguments("--disable-notifications", "--lang=tr-TR");

        // EAGER: navigation (driver.get and clicks that navigate) returns at DOMContentLoaded instead of the
        // window "load" event. The site keeps loading banner video, fonts and third-party tracking scripts long
        // after the page is usable, so with the default strategy a click could block until ChromeDriver gave up
        // ("Timed out receiving message from renderer: 60.000") even though the next page was already on screen.
        // Nothing is lost: every test step waits for a concrete element or condition, never for "load".
        options.setPageLoadStrategy(PageLoadStrategy.EAGER);

        // Start-up hardening. Each flag removes a known reason for "DevToolsActivePort file doesn't exist",
        // the error Chrome gives when it dies before ChromeDriver can attach:
        //  - first-run / default-browser dialogs can block start-up on a fresh profile;
        //  - /dev/shm is tiny in containers and on some CI runners, which crashes the renderer;
        //  - newer Chrome rejects the DevTools websocket unless the origin is allowed explicitly.
        options.addArguments("--no-first-run", "--no-default-browser-check",
                "--disable-dev-shm-usage", "--remote-allow-origins=*");

        // The Chrome sandbox cannot start inside most CI containers (and when running as root), so it is
        // switched off there only. On a developer machine the sandbox stays on, as in normal browsing.
        if (System.getenv("CI") != null || Boolean.getBoolean("noSandbox")) {
            options.addArguments("--no-sandbox");
        }

        // A fixed profile directory (-DprofileDir=C:\temp\selenium-profile). Some managed machines show Chrome's
        // "Sign in to Chrome" first-run screen on every fresh temporary profile and hand the start-up over to
        // another process, which ChromeDriver reads as a crash. A profile that already finished first-run
        // (open it once by hand and click "Stay signed out") starts cleanly. Use it with one browser at a
        // time: two Chrome instances cannot share a profile, so do not combine it with parallel execution.
        String profileDir = System.getProperty("profileDir");
        if (profileDir != null && !profileDir.isBlank()) {
            options.addArguments("--user-data-dir=" + profileDir);
        }

        // Escape hatch for a locked-down machine without editing code: -DchromeArgs="--disable-gpu,--foo"
        String extra = System.getProperty("chromeArgs");
        if (extra != null && !extra.isBlank()) {
            options.addArguments(extra.split(","));
        }

        // Capture the browser console so a failing test can attach JavaScript errors as evidence.
        LoggingPreferences logs = new LoggingPreferences();
        logs.enable(LogType.BROWSER, Level.ALL);
        options.setCapability("goog:loggingPrefs", logs);
        return options;
    }

    private static FirefoxOptions firefoxOptions() {
        FirefoxOptions options = new FirefoxOptions();

        // Same fixed viewport as Chrome, for the same reason: one DOM everywhere.
        options.addArguments("--width=1920", "--height=1080");
        if (TestConfig.headless()) {
            options.addArguments("-headless");
        }

        // Same page load strategy as Chrome, see chromeOptions().
        options.setPageLoadStrategy(PageLoadStrategy.EAGER);

        options.addPreference("intl.accept_languages", "tr-TR");
        // 2 = block: no "allow notifications" prompt covering the page.
        options.addPreference("permissions.default.desktop-notification", 2);
        return options;
    }

    /**
     * Verbose ChromeDriver log in target/chromedriver.log (switch off with -DdriverLog=false). When Chrome
     * fails to start, this file shows the exact reason (blocked executable, bad flag, version mismatch)
     * instead of the generic "crashed". It lives under target/, so it is never committed.
     */
    private static ChromeDriverService driverService() {
        ChromeDriverService.Builder builder = new ChromeDriverService.Builder();
        if (!"false".equalsIgnoreCase(System.getProperty("driverLog"))) {
            File log = new File("target/chromedriver.log");
            //noinspection ResultOfMethodCallIgnored
            log.getParentFile().mkdirs();
            builder.withLogFile(log).withVerbose(true);
        }
        return builder.build();
    }
}
