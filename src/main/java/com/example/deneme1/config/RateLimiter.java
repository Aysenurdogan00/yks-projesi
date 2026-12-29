package com.example.deneme1.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

// Basit bellek içi hız sınırlayıcı (deneme-yanılma ve e-posta spam'ine karşı).
// Tek sunucuda yeterli; birden fazla sunucu çalıştırılırsa Redis vb. gerekir.
@Component
public class RateLimiter {

    private final Map<String, Deque<Long>> hits = new HashMap<>();

    // Pencere içinde max'ı aştıysa false döner; aşmadıysa bir hak harcar
    public synchronized boolean allow(String key, int max, long windowMs) {
        Deque<Long> q = prune(key, windowMs);
        if (q.size() >= max) return false;
        q.addLast(System.currentTimeMillis());
        return true;
    }

    // Hak harcamadan sadece engelli mi diye bakar
    public synchronized boolean blocked(String key, int max, long windowMs) {
        return prune(key, windowMs).size() >= max;
    }

    // Bir başarısız denemeyi kaydeder
    public synchronized void fail(String key, long windowMs) {
        prune(key, windowMs).addLast(System.currentTimeMillis());
    }

    public synchronized void clear(String key) {
        hits.remove(key);
    }

    private Deque<Long> prune(String key, long windowMs) {
        if (hits.size() > 20000) hits.clear(); // bellek şişmesine karşı güvenlik
        Deque<Long> q = hits.computeIfAbsent(key, k -> new ArrayDeque<>());
        long limit = System.currentTimeMillis() - windowMs;
        while (!q.isEmpty() && q.peekFirst() < limit) q.removeFirst();
        return q;
    }

    public static String clientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip != null && !ip.isBlank()) return ip.split(",")[0].trim();
        return request.getRemoteAddr();
    }
}
