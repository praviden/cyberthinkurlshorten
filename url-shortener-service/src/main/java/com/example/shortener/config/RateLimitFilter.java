package com.example.shortener.config;

import com.github.benmanes.caffeine.cache.Cache;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class RateLimitFilter extends OncePerRequestFilter {
    private static final long WINDOW_MILLIS = 60_000;

    private final Cache<String, RateLimitWindow> rateLimitCache;
    private final int requestLimit;

    public RateLimitFilter(Cache<String, RateLimitWindow> rateLimitCache,
                           @Value("${shortener.rate-limit-requests:60}") int requestLimit) {
        if (requestLimit < 1) {
            throw new IllegalArgumentException("shortener.rate-limit-requests must be positive");
        }
        this.rateLimitCache = rateLimitCache;
        this.requestLimit = requestLimit;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String clientKey = request.getRemoteAddr();
        long now = System.currentTimeMillis();
        AtomicBoolean allowed = new AtomicBoolean();
        rateLimitCache.asMap().compute(clientKey, (key, current) -> {
            if (current == null || now - current.startedAtMillis() >= WINDOW_MILLIS) {
                allowed.set(true);
                return new RateLimitWindow(now, 1);
            }
            if (current.requests() < requestLimit) {
                allowed.set(true);
                return new RateLimitWindow(current.startedAtMillis(), current.requests() + 1);
            }
            return current;
        });

        if (!allowed.get()) {
            response.setStatus(429);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write("{\"error\":\"Rate limit exceeded\"}");
            return;
        }
        filterChain.doFilter(request, response);
    }
}
