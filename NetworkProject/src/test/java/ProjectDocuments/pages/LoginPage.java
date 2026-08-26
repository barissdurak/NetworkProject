package ProjectDocuments.pages;

import ProjectDocuments.actions.ElementActions;
import ProjectDocuments.driver.DriverManager;
import org.junit.jupiter.api.Assertions;
import org.openqa.selenium.By;

public class LoginPage extends BasePage {

    private final ElementActions actions = new ElementActions();

    private final By emailInput = By.cssSelector("input[type='email'], input[name*='email' i]");
    private final By passwordInput = By.cssSelector("input[type='password']");
    private final By loginBtn = By.id("emailLoginBtn");

    // login başarılı olunca header'da user/account ikon/linki görünür
    private final By accountIcon = By.cssSelector("a.new-header__link.-customer, a[href*='/customer']");

    public boolean isAt() {
        return actions.isPresent(emailInput, 5)
                && actions.isPresent(passwordInput, 5)
                && actions.isPresent(loginBtn, 5);
    }

    public void login(String email, String password) {
        Assertions.assertTrue(isAt(), "Login formu görünmedi. (LoginPage.isAt() false)");

        actions.type(emailInput, email);
        actions.type(passwordInput, password);

        actions.safeClick(loginBtn);
        actions.pageReady();

        // ✅ login sonrası URL login'den çıksın diye bekle (7sn)
        boolean leftLoginUrl = waitUntilUrlNotContains("/customer/login", 7);
        Assertions.assertTrue(leftLoginUrl,
                "Login sonrası hala login URL'indesin. Login başarısız olabilir. URL: " + DriverManager.getDriver().getCurrentUrl());

        // ✅ ekstra: kullanıcı ikonu gelmiş mi (gelmezse de test patlasın istemiyorsan bunu assert yerine if yapabiliriz)
        Assertions.assertTrue(actions.isPresent(accountIcon, 7),
                "Login sonrası kullanıcı/account ikonu bulunamadı (login gerçekleşmemiş olabilir).");
    }

    private boolean waitUntilUrlNotContains(String part, int seconds) {
        long end = System.currentTimeMillis() + (seconds * 1000L);
        while (System.currentTimeMillis() < end) {
            String url = DriverManager.getDriver().getCurrentUrl();
            if (url != null && !url.contains(part)) return true;
            actions.pause(250);
        }
        return false;
    }

    public boolean isLoggedIn() {
        String url = DriverManager.getDriver().getCurrentUrl();
        return url != null && !url.contains("/customer/login");
    }

    public boolean isImplemented() {
        return true;
    }
}
