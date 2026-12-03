package com.motorcare.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Process-local throttle for public authentication endpoints. Use a shared store at scale. */
@Component
public class AuthRateLimitFilter extends OncePerRequestFilter {
    private static final long WINDOW_SECONDS = 15 * 60;
    private static final int LOGIN_LIMIT = 10;
    private static final int REGISTER_LIMIT = 5;
    private final Map<String, ArrayDeque<Instant>> attempts = new ConcurrentHashMap<>();
    private final Clock clock;
    private final ObjectMapper mapper;

    @Autowired
    public AuthRateLimitFilter(ObjectMapper mapper) { this(mapper, Clock.systemUTC()); }
    AuthRateLimitFilter(ObjectMapper mapper, Clock clock) { this.mapper = mapper; this.clock = clock; }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return !"POST".equalsIgnoreCase(request.getMethod()) ||
                !("/api/auth/login".equals(path) || "/api/auth/register".equals(path) || "/api/auth/forgot-password".equals(path));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        int limit = path.endsWith("/login") ? LOGIN_LIMIT : REGISTER_LIMIT;
        if (path.endsWith("/forgot-password")) limit = 5;
        String key = path + ":" + request.getRemoteAddr();
        Instant now = clock.instant();
        ArrayDeque<Instant> bucket = attempts.computeIfAbsent(key, ignored -> new ArrayDeque<>());
        synchronized (bucket) {
            while (!bucket.isEmpty() && bucket.peekFirst().isBefore(now.minusSeconds(WINDOW_SECONDS))) bucket.removeFirst();
            if (bucket.size() >= limit) {
                response.setStatus(429);
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                response.setHeader("Retry-After", Long.toString(Math.max(1, WINDOW_SECONDS -
                        java.time.Duration.between(bucket.peekFirst(), now).getSeconds())));
                mapper.writeValue(response.getOutputStream(), Map.of("message", "Too many authentication attempts. Please try again later."));
                return;
            }
            bucket.addLast(now);
        }
        chain.doFilter(request, response);
    }
}
