package ProjectDocuments.config;

public final class TestConfig {

    private TestConfig() {}

    public static String baseUrl() {
        return System.getProperty("baseUrl", "https://www.network.com.tr/");
    }

    /**
     * Test account e-mail. Never hard-code credentials in the repository.
     * Pass it at runtime:  mvn test -Dusername=... -Dpassword=...
     * or export it as an environment variable: TEST_USERNAME / TEST_PASSWORD
     */
    public static String username() {
        return required("username", "TEST_USERNAME");
    }

    public static String password() {
        return required("password", "TEST_PASSWORD");
    }

    private static String required(String systemProperty, String environmentVariable) {
        String value = System.getProperty(systemProperty);
        if (value == null || value.isBlank()) {
            value = System.getenv(environmentVariable);
        }
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Missing credentials. Provide -D" + systemProperty
                            + "=<value> or set the " + environmentVariable + " environment variable.");
        }
        return value;
    }
}
