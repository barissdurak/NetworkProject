package ProjectDocuments.pages;

import ProjectDocuments.actions.ElementActions;
import ProjectDocuments.config.TestConfig;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.TimeoutException;

public class MainPage extends BasePage {

    private final ElementActions actions = new ElementActions();

    private final By acceptCookies = By.cssSelector("button#onetrust-accept-btn-handler");

    // Kadın/Erkek popup (overlay) + close
    private final By genderModalOverlay = By.cssSelector("div.n-modal__overlay");
    private final By genderModalClose   = By.cssSelector(".n-modal__close, button[aria-label='Close'], button[aria-label='Kapat']");

    // login entry (üstteki user ikon)
    private final By loginEntry = By.cssSelector("a.new-header__link.-customer, a[href*='/customer/login']");

    public MainPage openHome() {
        driver().get(TestConfig.baseUrl());
        actions.pageReady();
        return this;
    }

    public MainPage acceptCookiesIfPresent() {
        try {
            actions.click(acceptCookies);
            System.out.println("   ✓ Çerez popup kabul edildi");
        } catch (TimeoutException | NoSuchElementException e) {
            System.out.println("   ⓘ Çerez popup görünmedi, devam");
        }
        return this;
    }

    public MainPage closeGenderModalIfPresent() {
        try {
            if (actions.isPresent(genderModalOverlay, 2)) {
                try {
                    actions.click(genderModalClose);
                    System.out.println("   ✓ Kadın/Erkek popup kapatıldı");
                } catch (Exception ignore) {
                    actions.pressEscape();
                    System.out.println("   ✓ Kadın/Erkek popup ESC ile kapatıldı");
                }
                actions.waitInvisibility(genderModalOverlay, 5);
            }
        } catch (Exception e) {
            System.out.println("   ⓘ Kadın/Erkek popup handle sırasında hata, devam");
        }
        return this;
    }

    public MainPage goToLogin() {
        // login tıklamadan önce overlay kalmasın
        closeGenderModalIfPresent();
        actions.click(loginEntry);
        actions.pageReady();
        return this;
    }
}
