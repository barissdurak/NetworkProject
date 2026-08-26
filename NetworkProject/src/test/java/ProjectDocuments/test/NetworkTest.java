package ProjectDocuments.test;

import ProjectDocuments.config.TestConfig;
import ProjectDocuments.driver.BaseTest;
import ProjectDocuments.flows.NetworkFlow;
import org.junit.jupiter.api.Test;

public class NetworkTest extends BaseTest {

    @Test
    void network_login_and_add_to_basket() {

        System.out.println("=== network login olma ===");

        new NetworkFlow()
                .openHomepage()
                .loginAs("test user", TestConfig.username(), TestConfig.password())
                .loginAndAddToBasketFlow();

        System.out.println("=== TEST BİTTİ ===");
    }
}
