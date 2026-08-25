package gateway;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class TokenBucketRateLimiter {
    private final int maxTokens;
    private final int refillRate;
    private final ConcurrentHashMap<String, AtomicInteger> buckets = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    public TokenBucketRateLimiter(int maxTokens, int refillRate, long refillPeriod, TimeUnit unit) {
        this.maxTokens = maxTokens;
        this.refillRate = refillRate;

        // Background thread to refill tokens periodically across all client IPs
        scheduler.scheduleAtFixedRate(this::refillAll, refillPeriod, refillPeriod, unit);
    }

    public boolean allowRequest(String clientIp) {
        AtomicInteger tokens = buckets.computeIfAbsent(clientIp, k -> new AtomicInteger(maxTokens));
        
        while (true) {
            int currentTokens = tokens.get();
            if (currentTokens <= 0) {
                return false;
            }
            if (tokens.compareAndSet(currentTokens, currentTokens - 1)) {
                return true;
            }
        }
    }

    private void refillAll() {
        for (AtomicInteger tokens : buckets.values()) {
            tokens.updateAndGet(current -> Math.min(maxTokens, current + refillRate));
        }
    }

    public void shutdown() {
        scheduler.shutdown();
    }
}