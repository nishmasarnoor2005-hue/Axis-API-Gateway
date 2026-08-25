package gateway;

import java.time.Instant;

public class AnalyticsLogger {
    public static void log(String clientIp, String method, String path, int statusCode, long durationMs) {
        System.out.printf("[%s] %s | %s %s | Status: %d | Latency: %d ms%n",
                Instant.now(), clientIp, method, path, statusCode, durationMs);
    }
}