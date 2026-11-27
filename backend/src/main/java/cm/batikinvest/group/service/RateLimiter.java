package cm.batikinvest.group.service;

import cm.batikinvest.group.common.ApiException;
import cm.batikinvest.group.config.AppProperties;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/** Limitation simple en memoire (protection anti-spam, un seul noeud). */
@Component
public class RateLimiter {

    private final Map<String, Deque<Instant>> hits = new ConcurrentHashMap<>();
    private final int limitPerHour;

    public RateLimiter(AppProperties properties) {
        this.limitPerHour = properties.getRateLimit().getRequestCreationPerHour();
    }

    public void checkRequestCreation(String clientKey) {
        Instant now = Instant.now();
        Deque<Instant> bucket = hits.computeIfAbsent(clientKey == null ? "inconnu" : clientKey, k -> new ArrayDeque<>());
        synchronized (bucket) {
            Instant threshold = now.minus(1, ChronoUnit.HOURS);
            while (!bucket.isEmpty() && bucket.peekFirst().isBefore(threshold)) {
                bucket.pollFirst();
            }
            if (bucket.size() >= limitPerHour) {
                throw ApiException.tooManyRequests(
                        "Trop de demandes envoyees depuis ce poste. Merci de reessayer plus tard ou de nous appeler.");
            }
            bucket.addLast(now);
        }
        if (hits.size() > 5000) {
            hits.entrySet().removeIf(e -> e.getValue().isEmpty());
        }
    }
}
