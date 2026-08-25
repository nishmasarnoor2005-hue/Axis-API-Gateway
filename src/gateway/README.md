# Axis: High-Performance Java API Gateway

Axis is a lightweight, zero-dependency API Gateway built with Core Java and Java Concurrency primitives. It serves as a unified entry point for microservices, handling traffic interception, rate limiting, request proxying, and analytics tracking.

## Architecture & Features

- **Built-in Web Server**: Uses `com.sun.net.httpserver.HttpServer` with cached thread pooling for lightweight, concurrent request handling.
- **Token Bucket Rate Limiter**: Thread-safe algorithm implemented using `AtomicInteger` (CAS operations) and `ScheduledExecutorService` for periodic token refills to mitigate spam and DDoS vectors.
- **Reverse Proxy**: Native `java.net.http.HttpClient` pipeline forwarding valid HTTP/1.1 requests to upstream services while filtering restricted hop-by-hop headers.
- **Analytics & Observability**: Real-time logging capturing client IP, HTTP verb, path, response status codes, and round-trip latencies.

## Project Structure

```text
AxisGateway/
├── src/
│   └── gateway/
│       ├── AxisGatewayApp.java       # Server bootstrap & routing
│       ├── TokenBucketRateLimiter.java # Thread-safe token bucket logic
│       ├── ProxyHandler.java         # Reverse proxy & header sanitization
│       └── AnalyticsLogger.java      # Performance & latency tracker
└── README.md