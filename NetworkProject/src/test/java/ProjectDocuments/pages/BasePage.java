package ProjectDocuments.pages;

import ProjectDocuments.driver.DriverManager;
import org.openqa.selenium.WebDriver;

public abstract class BasePage {
    protected WebDriver driver() {
        return DriverManager.getDriver();
    }
}
