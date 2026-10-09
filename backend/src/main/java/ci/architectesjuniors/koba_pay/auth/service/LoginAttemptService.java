package ci.architectesjuniors.koba_pay.auth.service;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.stereotype.Component;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;

@Component
public class LoginAttemptService {

    static final int MAX_ATTEMPTS = 5;

    // expireAfterWrite : la fenêtre démarre au premier échec. maximumSize : pas de
    // saturation mémoire.
    private final Cache<String, AtomicInteger> failures = Caffeine.newBuilder()
            .expireAfterWrite(Duration.ofMinutes(15)).maximumSize(10_000).build();

    public boolean isLocked(String key) {
        AtomicInteger count = failures.getIfPresent(key);
        return count != null && count.get() >= MAX_ATTEMPTS;
    }

    public void recordFailure(String key) {
        failures.get(key, k -> new AtomicInteger()).incrementAndGet();
    }

    public void reset(String key) {
        failures.invalidate(key);
    }
}