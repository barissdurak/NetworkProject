# NetworkProject — Selenium UI Test Automation

End-to-end UI test automation for [network.com.tr](https://www.network.com.tr/), a Turkish fashion e-commerce site.
The suite drives a real browser through the core purchase path: sign in, browse a category, pick a product and size, add it to the basket, and verify the basket page.

Built with **Java 17 · Selenium 4 · JUnit 5 · Maven**, using a layered Page Object architecture.

---

## Scenario under test

`NetworkTest.network_login_and_add_to_basket`

| Step | What happens | Verified |
|---|---|---|
| 1 | Open the homepage | URL contains `network.com.tr` |
| 2 | Dismiss the cookie banner and the gender-selection modal | handled if present, skipped if not |
| 3 | Sign in with a test account | login form is reachable, URL leaves `/customer/login`, account icon appears |
| 4 | Open the *Erkek* (men's) category | — |
| 5 | Scroll the listing and open a randomly chosen product | product cards exist |
| 6 | Select the first available (non-disabled) size | at least one selectable size exists |
| 7 | Add the product to the basket | — |
| 8 | Go to the basket via the mini-cart, falling back to the header cart icon | basket page shows the "Alışveriş Sepetim" heading |

Picking the product at random means the test is not tied to a single SKU that may go out of stock — each run exercises a different product detail page.

---

## Architecture

The project separates *what* the test does from *how* it talks to the browser, so a selector change touches one file instead of every test.

```
src/test/java/ProjectDocuments/
├── config/
│   ├── TestConfig.java      # base URL and credentials, all overridable at runtime
│   └── WaitConfig.java      # timeout, polling interval, retry settings
├── driver/
│   ├── DriverFactory.java   # builds ChromeDriver, headless toggle
│   ├── DriverManager.java   # ThreadLocal driver holder — safe for parallel execution
│   └── BaseTest.java        # per-test setup/teardown + screenshot capture
├── actions/
│   └── ElementActions.java  # explicit waits, safe click with JS fallback, scroll helpers
├── pages/
│   ├── BasePage.java
│   ├── MainPage.java        # homepage, cookie banner, gender modal, login entry
│   ├── LoginPage.java       # login form and post-login assertions
│   └── ProductPage.java     # category, product listing, size selection, basket
├── flows/
│   └── NetworkFlow.java     # business-level steps composed from page objects
├── bdd/
│   └── Step.java            # prints each step as it runs, for readable console output
└── test/
    └── NetworkTest.java     # the scenario itself
```

**Layer responsibilities**

- **`actions`** wraps every interaction in an explicit wait (`ExpectedConditions.elementToBeClickable`, `visibilityOfElementLocated`) rather than a bare `findElement`, and falls back to a JavaScript click when an overlay intercepts a normal one — a common failure mode on this site's modals.
- **`pages`** hold locators and page-specific behaviour. Nothing outside a page object knows a CSS selector.
- **`flows`** compose page objects into readable business steps, so the test class reads as a scenario rather than a click script.
- **`driver`** keeps the WebDriver instance in a `ThreadLocal`, so the suite can be run in parallel without tests sharing a browser.

**On failure**, `BaseTest` captures a screenshot to `target/screenshots/<TestClass>_<testMethod>.png` before quitting the driver.

---

## Running the tests

**Requirements:** JDK 17+, Maven 3.8+, and Google Chrome installed. The ChromeDriver binary is *not* committed — Selenium Manager (built into Selenium 4) downloads a matching driver automatically.

```bash
mvn test -Dusername="your@email.com" -Dpassword="your-password"
```

Credentials can also come from the environment instead of the command line:

```bash
export TEST_USERNAME="your@email.com"
export TEST_PASSWORD="your-password"
mvn test
```

If neither is provided the run fails immediately with a clear message, rather than silently attempting an anonymous login.

### Runtime options

| Property | Default | Purpose |
|---|---|---|
| `-Dusername` / `TEST_USERNAME` | *(required)* | Test account e-mail |
| `-Dpassword` / `TEST_PASSWORD` | *(required)* | Test account password |
| `-DbaseUrl` | `https://www.network.com.tr/` | Target environment |
| `-Dheadless` | `false` | Run Chrome headless — set `true` in CI |
| `-Dtimeout` | `15` | Default explicit-wait timeout, in seconds |
| `-DretryAttempts` | `3` | Retry count for flaky interactions |

Example CI-style run:

```bash
mvn test -Dheadless=true -Dtimeout=20
```

---

## Notes

- **No credentials in the repository.** Account details are supplied at runtime only; `.gitignore` blocks `.env` and credential files from being committed by accident.
- **No driver binaries in the repository.** Committed drivers go stale the moment Chrome updates; Selenium Manager resolves the right one per machine.
- The suite targets a live public website, so a run depends on that site being reachable and on the test account remaining valid.
