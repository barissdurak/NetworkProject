package ProjectDocuments.config;

import java.time.Duration;

public final class WaitConfig {
    private static final long DEFAULT_TIMEOUT = 15;
    private static final long DEFAULT_POLLING = 200;

    private WaitConfig() {}

    public static Duration timeout() {
        return Duration.ofSeconds(Long.parseLong(System.getProperty("timeout", String.valueOf(DEFAULT_TIMEOUT))));
    }

    public static Duration polling() {
        return Duration.ofMillis(DEFAULT_POLLING);
    }

    public static int retryAttempts() {
        return Integer.parseInt(System.getProperty("retryAttempts", "3"));
    }

    public static Duration retrySleep() {
        return Duration.ofMillis(Long.parseLong(System.getProperty("retrySleepMs", "250")));
    }
}
