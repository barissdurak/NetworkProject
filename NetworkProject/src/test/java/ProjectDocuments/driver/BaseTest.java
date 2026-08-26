package ProjectDocuments.driver;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestInfo;
import org.openqa.selenium.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public abstract class BaseTest {

    @BeforeEach
    void setUp() {
        WebDriver driver = DriverFactory.createDriver();
        DriverManager.setDriver(driver);

        System.out.println("✅ BaseTest setUp driver=" + driver);
    }

    @AfterEach
    void tearDown(TestInfo testInfo) {
        WebDriver driver = DriverManager.getDriver();

        // ✅ TEST FAIL olduysa screenshot al
        if (testInfo.getTestMethod().isPresent()) {
            try {
                // JUnit fail olduysa exception fırlatmıştır → burada driver hala açık
                takeScreenshot(testInfo);
            } catch (Exception ignored) {
            }
        }

        DriverManager.quitDriver();
    }

    private void takeScreenshot(TestInfo testInfo) {
        WebDriver driver = DriverManager.getDriver();
        if (driver == null) return;

        try {
            byte[] png = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);

            String className = testInfo.getTestClass()
                    .map(Class::getSimpleName)
                    .orElse("UnknownClass");

            String methodName = testInfo.getTestMethod()
                    .map(m -> m.getName())
                    .orElse("unknownTest");

            Path dir = Path.of(System.getProperty("user.dir"), "target", "screenshots");
            Files.createDirectories(dir);

            Path file = dir.resolve(className + "_" + methodName + ".png");
            Files.write(file, png);

            System.out.println("📸 Screenshot saved: " + file.toAbsolutePath());

        } catch (IOException | WebDriverException e) {
            System.out.println("❌ Screenshot alınamadı: " + e.getMessage());
        }
    }
}
