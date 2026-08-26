package ProjectDocuments.flows;

import ProjectDocuments.bdd.Step;
import ProjectDocuments.driver.DriverManager;
import ProjectDocuments.pages.LoginPage;
import ProjectDocuments.pages.MainPage;
import ProjectDocuments.pages.ProductPage;
import org.junit.jupiter.api.Assertions;

public class NetworkFlow {

    private final MainPage mainPage = new MainPage();
    private final LoginPage loginPage = new LoginPage();
    private final ProductPage productPage = new ProductPage();

    // GIVEN
    public NetworkFlow openHomepage() {
        System.out.println("➡️ ekran açılır");

        mainPage.openHome()
                .acceptCookiesIfPresent()
                .closeGenderModalIfPresent();

        Assertions.assertTrue(
                DriverManager.getDriver().getCurrentUrl().contains("network.com.tr"),
                "Homepage açılamadı"
        );

        System.out.println("   ✓ ekran açılır");
        return this;
    }

    // WHEN
    public NetworkFlow loginAs(String userLabel, String email, String password) {
        Step.run("➡️ \"" + userLabel + "\" kullanıcısı ile login olunur", () -> {
            mainPage.goToLogin();
            loginPage.login(email, password);
            System.out.println("   ✓ ➡️ \"" + userLabel + "\" kullanıcısı ile login olunur");
        });
        return this;
    }

    // WHEN
    public NetworkFlow loginAndAddToBasketFlow() {
        Step.run("login sonrası erkek -> ürün seç -> beden seç -> sepete ekle -> sepete git", () -> {
            productPage.goErkekCategory();
            productPage.scrollAndOpenRandomProduct();
            productPage.chooseAnyAvailableSize();
            productPage.addToBasket();
            productPage.goBasket(); // burada "Alışveriş Sepetim" assert + 1.5 sn bekleme var
        });
        return this;
    }
}
