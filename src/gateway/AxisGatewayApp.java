package gateway;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class AxisGatewayApp {
    private static final int GATEWAY_PORT = 8080;
    // Default upstream target (free public mock API)
    private static final String UPSTREAM_URL = "https://jsonplaceholder.typicode.com";

    public static void main(String[] args) throws Exception {
        // Token Bucket config: 5 max tokens burst, refills 2 tokens every 3 seconds
        TokenBucketRateLimiter rateLimiter = new TokenBucketRateLimiter(5, 2, 3, TimeUnit.SECONDS);

        HttpServer server = HttpServer.create(new InetSocketAddress(GATEWAY_PORT), 0);

        // Route all requests to ProxyHandler
        server.createContext("/", new ProxyHandler(UPSTREAM_URL, rateLimiter));

        // Use cached thread pool for concurrent request handling
        server.setExecutor(Executors.newCachedThreadPool());

        server.start();
        System.out.println("==================================================");
        System.out.println("  Axis API Gateway is running on port " + GATEWAY_PORT);
        System.out.println("  Forwarding requests to: " + UPSTREAM_URL);
        System.out.println("  Rate limit: 5 burst requests (2 tokens / 3s refill)");
        System.out.println("==================================================");
    }
}