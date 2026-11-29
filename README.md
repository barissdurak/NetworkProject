# network-ui-tests — Selenium UI Test Automation

End-to-end UI tests for [network.com.tr](https://www.network.com.tr/), a Turkish fashion e-commerce site.
The suite covers search, login validation and the full basket lifecycle (add, verify, remove), plus page-health
quality gates. It runs on Chrome and Firefox, locally or on a Selenium Grid, and every failure is explained, not
just photographed: a likely-cause category, the steps taken, the failed network requests and the console.

Built with **Java 17 · Selenium 4 · JUnit 5 · AssertJ · Allure · ArchUnit · Maven · GitHub Actions**.

---

## What is covered

| Area | Test | Tag | Needs account |
|---|---|---|---|
| Search | Searching for `gömlek`, `pantolon`, `ceket` returns mostly matching products (data-driven) | `smoke` | no |
| Login | Submitting an empty login form shows a message for each required field | `smoke` | no |
| Basket | A guest adds a random in-stock product; the basket shows that product and size | `smoke` | no |
| Basket | The basket price never exceeds the listed price | `regression` | no |
| Basket | Removing the only item (with the confirmation dialog) leaves an empty basket | `regression` | no |
| Basket | A logged-in user can add a product to the basket | `regression` | yes |
| Login | A registered user can log in | `regression` | yes |
| Page health | Home and category pages: no failed first-party requests, no first-party console errors, DOMContentLoaded within budget | `quality` | no |
| Architecture | Layer rules and the no-sleep / no-implicit-wait rules are enforced by ArchUnit | `unit` | no |
| Utility | Turkish price parsing, Turkish-safe text comparison, failure classification | `unit` | no |

Tests that need an account **skip themselves** (JUnit assumption) when no credentials are configured, so a run
without secrets is green and honest instead of red for a reason that is not a bug.

---

## Architecture

```mermaid
flowchart LR
    T[tests<br/>assert] --> F[flows<br/>business steps]
    T --> P[pages<br/>locators]
    F --> P
    P --> A[actions<br/>waits, clicks]
    A --> O[OverlayGuard<br/>pop-ups]
    A --> D[(WebDriver)]
    B[BaseTest] --> DF[DriverFactory<br/>chrome / firefox / grid]
    DF --> D
    B --> E[FailureEvidenceExtension<br/>diagnosis]
    E --> D
```

```
src/test/java/com/barisdurak/network/
├── config/      TestConfig (runtime settings), WaitConfig (all timeouts in one place)
├── driver/      DriverFactory (Chrome, Firefox, remote Grid), DriverManager (ThreadLocal driver)
├── support/     BaseTest, FailureEvidenceExtension, FailureClassifier, PageHealth,
│                ReportMetadata, Steps, Text (Turkish-safe comparison)
├── actions/     ElementActions (condition-based waits, safe click), OverlayGuard (pop-up handling)
├── pages/       Header, HomePage, LoginPage, ProductListPage, ProductPage, BasketPage, SiteOverlays
├── flows/       ShoppingFlow: business steps composed from page objects
├── domain/      ProductInfo, BasketItem, Prices (value types and price parsing)
└── tests/       LoginTest, SearchTest, BasketTest, PageHealthTest, PricesTest
```

- **tests** state *what* is expected and own every assertion.
- **flows** compose page objects into business steps ("add a random product") and return data. They never assert.
- **pages** know locators and *how* to talk to one area of the site. Nothing outside a page object knows a CSS selector.
- **actions** is the only code that talks to Selenium's wait and click APIs, so the waiting policy lives in one place.

These rules are not just a convention: `ArchitectureTest` fails the build if a test imports Selenium, a page
object asserts, or anything outside `actions` uses `WebDriverWait`.

---

## Wait policy

The suite never sleeps for a fixed time. It waits for a *condition*, and the condition is as specific as the
situation allows.

| Situation | What the suite waits for |
|---|---|
| Element appears or becomes clickable | `FluentWait` (15 s, polls every 250 ms) that ignores `NoSuchElement` and `Stale`, so a re-render re-finds the element instead of failing |
| Page navigation | `PageLoadStrategy.EAGER`: returns at DOMContentLoaded. The site keeps loading video and trackers long after it is usable, so waiting for `load` made ChromeDriver time out on a page that was already on screen |
| Page "ready" | `document.readyState` is `interactive` or `complete`, then a landmark element |
| Skeleton / lazy rows | Locators exclude placeholders (`cartItem -lazy`), and reads re-run until titles are non-empty and stable |
| Cookie banner, gender modal | Not waited for at all. See below |
| Add to basket | The basket badge reaching the new number: an observable effect, not "2 seconds" |
| Anything flaky | Not retried in code. Retries belong in the runner (`-Dsurefire.rerunFailingTestsCount=1`), so a flaky test stays visible |

**Pop-ups are handled reactively, not with a wait.** A "wait 3 seconds for the cookie banner" costs time when it
does not appear and still misses a modal that shows up later. Instead `ElementActions` clicks natively, and only
if the click is intercepted does `OverlayGuard` check a list of known overlays (`SiteOverlays`), close whichever is
actually visible, and retry the same click. A JavaScript click is the last resort. A new pop-up on the site is one
line in `SiteOverlays`, and no test changes.

---

## Failure diagnosis

A screenshot shows *that* a test failed. A failing test here also says *why it probably failed*. The evidence is
captured by a `TestExecutionExceptionHandler` (not `TestWatcher`, which runs after teardown, when the browser is
already closed) and written to `target/evidence/<test>/`:

| File | Content |
|---|---|
| `analysis.txt` | Failure category with a one-line hint, from `FailureClassifier` |
| `steps.txt` | Every `Steps.run(...)` step before the failure, with outcome and duration |
| `network-summary.txt` | Requests made, failed (4xx/5xx), the five slowest, DOMContentLoaded / load time (Performance API) |
| `browser-console.log` | Console messages (Chromium) |
| `screenshot.png`, `page-source.html`, `url.txt` | The state of the page |

The classifier separates failures that need different people:

| Category | Typical cause | Who looks at it |
|---|---|---|
| `ENVIRONMENT` | Browser or driver session lost, renderer timeout | Infrastructure |
| `CONDITION_TIMEOUT` | The page never reached the awaited state | Check the network summary |
| `LOCATOR` | Element not found: probable site redesign | Test owner |
| `UI_STATE` | Click intercepted, element stale or not interactable | Overlay list / timing |
| `TEST_DATA` | No in-stock product with an available size | Not a bug, rerun |
| `PRODUCT_DEFECT` | An assertion failed | Candidate real bug |

The same files are attached to the Allure report. The report also groups failures by these categories
(`categories.json`) and records the target, browser, headless mode, Java and OS (`environment.properties`).

---

## Quality gates

- **Unit tests (`unit`)** run without a browser in seconds: price parsing, Turkish text normalisation, and every
  rule of the failure classifier.
- **Architecture tests (`unit`)** use ArchUnit to enforce the layering and the wait policy described above.
- **Page health (`quality`)** loads the home page and a category page and checks, for first-party traffic only:
  no failed requests, no `SEVERE` console errors, and DOMContentLoaded within a budget (`-DdomBudgetMs`, default
  10000). Third-party noise (analytics, ads) is ignored on purpose, so a red result points at something the shop
  owns. On Firefox the console check is skipped, because only Chromium exposes it.

---

## Design decisions (and why)

**`FluentWait` that ignores stale elements.** The site is a Vue application that re-renders after load, so an element
found a moment ago can be replaced, which throws `StaleElementReferenceException`. Ignoring it while polling re-finds
the element on the next tick instead of failing on a timing accident. Implicit waits are deliberately not set:
mixing them with explicit waits produces timeouts that add up unpredictably.

**One fixed viewport (1920×1080).** The site renders different markup per breakpoint, and headless Chrome ignores
`--start-maximized`. A fixed size means the same DOM on a laptop and on CI.

**The site renders some blocks twice** (desktop and mobile copies, one hidden by CSS). `findElement` can return the
hidden copy and fail with "not interactable", so locators that hit such blocks use `firstDisplayed`, which returns
the first element that is actually on screen. Likewise the add-to-basket button is only "disabled" through a CSS
class until a size is chosen, so `firstUsable` checks the class as well as the DOM state.

**Click fallback, not click default.** A native click is the more faithful user simulation, so it is always tried
first. Only when it fails for a known reason (an overlay intercepting it, or the element being re-rendered) is the
overlay closed and the click retried natively, and only then with JavaScript.

**A fresh browser per test.** A few seconds of startup buy complete isolation: no cookies, basket or login state
leaks between tests, order does not matter, and tests can run in parallel.

**Guest sessions for basket tests.** A basket does not need an account, and a guest session keeps the tests
independent of a shared test user (no leftover items from earlier runs, safe in parallel).

**Random product with a logged seed.** The suite picks a random in-stock product so it is not tied to one SKU that
may sell out. Randomness hurts reproducibility, so the seed is always logged: re-run the exact selection with
`-Dseed=<value>`. Sold-out picks are skipped and another product is tried (bounded).

**Assert invariants, not snapshots.** The basket price test asserts "never more than the listed price" rather than
"equal to it", because a campaign discount can legitimately lower the basket price while a higher one is always a
bug. The search test asserts "at least half of the results match the term" because the catalogue changes daily.

**Turkish-safe text comparison.** `toLowerCase()` depends on the machine's default locale (dotted/dotless i), and
WebDriver's `getText()` applies CSS `text-transform`, so a title can arrive in capitals. `Text.normalise` lower-cases
with an explicit Turkish locale so the same test passes on a Turkish laptop and an English CI runner.

**Evidence from Performance API, not DevTools.** Network data is read with `executeScript` over the browser's
Resource and Navigation Timing entries instead of the Chrome DevTools Protocol. It works the same on every browser
and on a remote Grid, and does not break whenever the installed Chrome is newer than Selenium's DevTools bindings.

**No credentials and no driver binaries in the repository.** Accounts come from the environment at runtime, and
Selenium Manager resolves the driver for the installed browser.

---

## Running the tests

**Requirements:** JDK 17+, Maven 3.8+, Google Chrome (or Firefox). The driver is downloaded automatically by
Selenium Manager.

```bash
# fast, no browser: unit and architecture tests
mvn test -Dgroups=unit

# everything that needs no account
mvn test -Dgroups="smoke,quality,unit"

# the full suite, including the account-based tests
mvn test -Dusername="your@email.com" -Dpassword="your-password"

# another browser, headless, two tests at once
mvn test -Dbrowser=firefox -Dheadless=true -Djunit.jupiter.execution.parallel.enabled=true
```

Credentials can also come from environment variables (`TEST_USERNAME`, `TEST_PASSWORD`).

### Selenium Grid

`docker-compose.yml` starts a Grid with a Chrome and a Firefox node. The tests are unchanged; only the driver
creation differs.

```bash
docker compose up -d
mvn test -DremoteUrl=http://localhost:4444 -Dbrowser=chrome -Dheadless=true
docker compose down
```

### Runtime options

| Property | Default | Purpose |
|---|---|---|
| `-Dgroups` | all | Tag list, comma = OR: `smoke`, `regression`, `quality`, `unit`, `smoke,unit` |
| `-Dbrowser` | `chrome` | `chrome` or `firefox` |
| `-DremoteUrl` / `SELENIUM_REMOTE_URL` | none | Selenium Grid or browser container, for example `http://localhost:4444` |
| `-Dheadless` | `false` | Run the browser headless (required on CI) |
| `-Dusername` / `TEST_USERNAME` | none | Test account e-mail (account tests skip without it) |
| `-Dpassword` / `TEST_PASSWORD` | none | Test account password |
| `-DbaseUrl` | `https://www.network.com.tr/` | Target environment |
| `-Dtimeout` | `15` | Default explicit-wait timeout in seconds |
| `-DoptionalTimeout` | `3` | Wait for UI that may legitimately not appear |
| `-DslowMo` | `0` | Pause in milliseconds after every step, to follow a run on screen (`-DslowMo=1500`) |
| `-DdomBudgetMs` | `10000` | DOMContentLoaded budget of the `quality` tests |
| `-Dseed` | random | Reproduce a random product selection |
| `-Dsurefire.rerunFailingTestsCount` | `0` | Retry failed tests (CI uses `1`) |
| `-Djunit.jupiter.execution.parallel.enabled` | `false` | Run tests in parallel |

---

## Reports

```bash
mvn allure:serve     # builds the Allure report and opens it in the browser
mvn allure:report    # builds it to target/site/allure-maven-plugin
```

## Continuous integration

`.github/workflows/ci.yml` has these jobs:

1. **verify** runs the unit and architecture tests on every push and pull request. No browser, so it is fast and
   cannot fail because of the site.
2. **ui** runs the selected tags on **Chrome and Firefox in parallel**, headless, each with one retry, and uploads
   the Allure results and any failure evidence. It runs **on demand only** (Actions → CI → Run workflow), see below.
3. **report** merges both browsers' results into one Allure report, kept as a build artifact.
4. **publish** deploys that report to GitHub Pages (on `main` only).

**Why the UI job is manual.** The target is a live shop behind a web application firewall (Imperva). From GitHub's
data-centre IP addresses it answers many requests with `Access denied, Error 15`, so a UI run on a hosted runner
fails for a reason that has nothing to do with the tests. The failure evidence of the first CI run showed exactly
that: a screenshot of the block page and 403 responses for the site's own scripts. Rather than hide the failures
with `continue-on-error`, the UI suite runs where the site accepts it (a developer machine, a self-hosted runner,
or the Docker Grid above), and CI guards what it can verify reliably.

Repository secrets `TEST_USERNAME` and `TEST_PASSWORD` are optional; without them the account tests skip.
Dependabot keeps Maven dependencies and the GitHub Actions versions current.

## Adding a test

1. Add a locator and a method to the page object that owns that area (or create one extending `BasePage`).
2. If it is a multi-page business step, add it to a flow and return the data the test needs.
3. Write the test in `tests/`, extend `BaseTest`, add a `@Tag`, and put the assertion in the test itself.
4. A new pop-up that blocks clicks? Add one entry to `SiteOverlays`.

## Limitations

- The suite targets a live public website, so a run depends on that site being reachable, on the catalogue having
  in-stock products, and on its markup. A site redesign breaks locators, and the site's firewall blocks GitHub-hosted runners (see Continuous integration).
- Chrome and Firefox are supported. Safari and mobile browsers are not covered.
- No payment or order placement: the tests stop at the basket on purpose, since placing orders on a production
  shop is not something a test should do.
