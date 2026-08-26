package ProjectDocuments.pages;

import ProjectDocuments.actions.ElementActions;
import org.junit.jupiter.api.Assertions;
import org.openqa.selenium.*;

import java.util.List;
import java.util.Random;

public class ProductPage extends BasePage {

    private final ElementActions actions = new ElementActions();
    private final Random rnd = new Random();

    // ÜST MENÜ: Erkek
    private final By erkekMenu = By.cssSelector("li.navbar__item[data-code='nw-erkek']");

    // Ürün liste kartları
    private final By productCards = By.cssSelector("div.products__item");

    // Ürün detay: bedenler
    private final By sizeButtons = By.cssSelector("div.size-selector__body button.size");

    // Sepete ekle (ürün detay)
    private final By addToCartBtn = By.cssSelector("div.size-selector__footer button.button.-primary");

    // Mini cart (Sepetim popup) - Sepete Git butonu
    private final By miniCartGoToCart = By.cssSelector("a.mini-cart__button.-goToCart");

    // Header sepet (fallback)
    private final By headerCart = By.cssSelector("a.new-header__link.-cart, a[href*='shopping-bag'], a[href*='cart']");

    // Cart page title: "Alışveriş Sepetim"
    private final By cartTitle = By.cssSelector("div.cartList__title strong");

    public void goErkekCategory() {
        actions.safeClick(erkekMenu);
        actions.pageReady();
    }

    public void scrollAndOpenRandomProduct() {
        actions.scrollBy(700);
        actions.pause(900);

        List<WebElement> cards = actions.findAll(productCards);
        Assertions.assertFalse(cards.isEmpty(), "Ürün kartları bulunamadı (div.products__item yok).");

        WebElement pick = cards.get(rnd.nextInt(cards.size()));

        WebElement clickable = pick;
        try {
            clickable = pick.findElement(By.cssSelector("a"));
        } catch (Exception ignore) {}

        ((JavascriptExecutor) driver()).executeScript("arguments[0].scrollIntoView({block:'center'});", clickable);
        actions.pause(300);
        clickable.click();
        actions.pageReady();
    }

    public void chooseAnyAvailableSize() {
        List<WebElement> sizes = actions.findAll(sizeButtons);
        Assertions.assertFalse(sizes.isEmpty(), "Beden butonları bulunamadı (button.size).");

        WebElement chosen = null;
        for (WebElement s : sizes) {
            String cls = s.getAttribute("class");
            boolean disabled = !s.isEnabled() || (cls != null && cls.toLowerCase().contains("disabled"));
            if (!disabled) { chosen = s; break; }
        }
        Assertions.assertNotNull(chosen, "Tıklanabilir beden bulunamadı.");

        chosen.click();
        actions.pause(400);
    }

    public void addToBasket() {
        actions.safeClick(addToCartBtn);
        actions.pause(2500); // 2-3 sn
    }

    public void goBasket() {

        // 1) Sepete ekle sonrası mini-cart çıktıysa Sepete Git'e bas
        if (actions.isPresent(miniCartGoToCart, 3)) {
            actions.safeClick(miniCartGoToCart);
            actions.pageReady();
        } else {
            // 2) Mini-cart yoksa header sepet ikonuna bas
            actions.safeClick(headerCart);
            actions.pageReady();
        }

        // ✅ Sepete gidildi mi kontrol + 1.5 sn bekle
        Assertions.assertTrue(
                actions.isPresent(cartTitle, 7) &&
                        actions.getText(cartTitle).toLowerCase().contains("alışveriş sepetim"),
                "Sepete gidilemedi. 'Alışveriş Sepetim' başlığı bulunamadı."
        );

        actions.pause(1500);
    }
}
