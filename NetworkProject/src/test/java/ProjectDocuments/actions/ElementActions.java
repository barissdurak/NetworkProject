package ProjectDocuments.actions;

import ProjectDocuments.driver.DriverManager;
import org.openqa.selenium.*;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.*;

import java.time.Duration;
import java.util.List;

public class ElementActions {

    // Default (hızlı) timeoutlar
    private static final int DEFAULT_SHORT = 3;
    private static final int DEFAULT_MEDIUM = 7;

    private WebDriver driver() {
        return DriverManager.getDriver();
    }

    private WebDriverWait wait(int seconds) {
        return new WebDriverWait(driver(), Duration.ofSeconds(seconds));
    }

    // ---------- basic waits ----------
    public WebElement visible(By by, int seconds) {
        return wait(seconds).until(ExpectedConditions.visibilityOfElementLocated(by));
    }

    public WebElement clickable(By by, int seconds) {
        return wait(seconds).until(ExpectedConditions.elementToBeClickable(by));
    }

    // ---------- actions ----------
    public void click(By by) {
        clickable(by, DEFAULT_MEDIUM).click();
    }

    // bazı overlay durumlarında click intercept olabiliyor -> JS fallback
    public void safeClick(By by) {
        try {
            click(by);
        } catch (ElementClickInterceptedException e) {
            WebElement el = visible(by, DEFAULT_MEDIUM);
            ((JavascriptExecutor) driver()).executeScript("arguments[0].click();", el);
        }
    }

    public void type(By by, String text) {
        WebElement el = visible(by, DEFAULT_MEDIUM);
        el.click();
        el.sendKeys(Keys.chord(Keys.CONTROL, "a"));
        el.sendKeys(Keys.DELETE);
        el.sendKeys(text);
    }

    public String getText(By by) {
        return visible(by, DEFAULT_MEDIUM).getText();
    }

    public List<WebElement> findAll(By by) {
        return driver().findElements(by);
    }

    public boolean isPresent(By by, int seconds) {
        try {
            wait(seconds).until(ExpectedConditions.presenceOfElementLocated(by));
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    // overload (LoginPage isAt için)
    public boolean isPresent(By by) {
        return isPresent(by, DEFAULT_SHORT);
    }

    public void waitInvisibility(By by, int seconds) {
        try {
            wait(seconds).until(ExpectedConditions.invisibilityOfElementLocated(by));
        } catch (TimeoutException ignore) {}
    }

    public void pressEscape() {
        new Actions(driver()).sendKeys(Keys.ESCAPE).perform();
    }

    public void pause(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    public void scrollBy(int px) {
        ((JavascriptExecutor) driver()).executeScript("window.scrollBy(0, arguments[0]);", px);
    }

    public void scrollIntoView(By by) {
        WebElement el = visible(by, DEFAULT_MEDIUM);
        ((JavascriptExecutor) driver()).executeScript("arguments[0].scrollIntoView({block:'center'});", el);
    }

    // sayfa tam yüklendi mi
    public void pageReady() {
        try {
            wait(DEFAULT_MEDIUM).until(d ->
                    ((JavascriptExecutor) d).executeScript("return document.readyState").equals("complete")
            );
        } catch (Exception ignore) {}
    }
}
