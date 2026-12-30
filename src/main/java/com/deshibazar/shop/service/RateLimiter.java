package com.deshibazar.shop.service;

import com.deshibazar.shop.exception.TooManyRequestsException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Counts how often something happened in a period, to stop password guessing and floods. Kept in memory. */
@Component
public class RateLimiter {

    private record Period(long endsAt, int used) {
    }

    private final Map<String, Period> periods = new ConcurrentHashMap<>();

    /** Counts one more use. False when there were already max uses in this period. */
    public boolean tryUse(String key, int max, Duration length) {
        long now = System.nanoTime();
        return periods.compute(key, (k, p) -> p == null || p.endsAt() - now <= 0 ? new Period(now + length.toNanos(), 1)
                : new Period(p.endsAt(), Math.min(p.used(), max) + 1)).used() <= max;
    }

    public void use(String key, int max, Duration length) {
        if (!tryUse(key, max, length)) {
            throw new TooManyRequestsException();
        }
    }

    /** Without counting. */
    public boolean isUsedUp(String key, int max) {
        Period p = periods.get(key);
        return p != null && p.endsAt() - System.nanoTime() > 0 && p.used() >= max;
    }

    public void reset(String key) {
        periods.remove(key);
    }

    public void resetAll() {
        periods.clear();
    }

    @Scheduled(initialDelayString = "PT5M", fixedDelayString = "PT5M")
    void forgetOldPeriods() {
        long now = System.nanoTime();
        periods.values().removeIf(p -> p.endsAt() - now <= 0);
    }
}
