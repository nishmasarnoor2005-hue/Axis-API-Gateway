package gateway;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class ProxyHandler implements HttpHandler {
    private final String backendTargetUrl;
    private final TokenBucketRateLimiter rateLimiter;
    private final HttpClient httpClient;

    public ProxyHandler(String backendTargetUrl, TokenBucketRateLimiter rateLimiter) {
        this.backendTargetUrl = backendTargetUrl;
        this.rateLimiter = rateLimiter;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        long startTime = System.currentTimeMillis();
        String clientIp = exchange.getRemoteAddress().getAddress().getHostAddress();
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().toString();

        // 1. Rate Limiting Check
        if (!rateLimiter.allowRequest(clientIp)) {
            String errorMsg = "{\"error\": \"429 Too Many Requests - Rate Limit Exceeded\"}";
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(429, errorMsg.length());
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(errorMsg.getBytes());
            }
            long duration = System.currentTimeMillis() - startTime;
            AnalyticsLogger.log(clientIp, method, path, 429, duration);
            return;
        }

        // 2. Reverse Proxy Request Forwarding
        int statusCode = 502;
        try {
            URI targetUri = URI.create(backendTargetUrl + path);
            HttpRequest.Builder reqBuilder = HttpRequest.newBuilder()
                    .uri(targetUri)
                    .timeout(Duration.ofSeconds(10));

            // Forward payload body for POST / PUT methods
            if ("POST".equalsIgnoreCase(method) || "PUT".equalsIgnoreCase(method)) {
                reqBuilder.method(method, HttpRequest.BodyPublishers.ofByteArray(exchange.getRequestBody().readAllBytes()));
            } else {
                reqBuilder.method(method, HttpRequest.BodyPublishers.noBody());
            }

            HttpResponse<byte[]> backendResponse = httpClient.send(reqBuilder.build(), HttpResponse.BodyHandlers.ofByteArray());
            statusCode = backendResponse.statusCode();

            // Forward backend response headers back to client
            backendResponse.headers().map().forEach((key, values) -> {
                if (!key.equalsIgnoreCase("Transfer-Encoding") && !key.equalsIgnoreCase("Content-Length")) {
                    for (String v : values) {
                        exchange.getResponseHeaders().add(key, v);
                    }
                }
            });

            byte[] responseBytes = backendResponse.body();
            exchange.sendResponseHeaders(statusCode, responseBytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(responseBytes);
            }
        } catch (Exception e) {
            String errorMsg = "{\"error\": \"502 Bad Gateway - Failed to reach upstream server\"}";
            exchange.sendResponseHeaders(502, errorMsg.length());
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(errorMsg.getBytes());
            }
        } finally {
            long duration = System.currentTimeMillis() - startTime;
            AnalyticsLogger.log(clientIp, method, path, statusCode, duration);
        }
    }
}