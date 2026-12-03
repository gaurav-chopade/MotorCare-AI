package com.motorcare.audit;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.Set;

public class AuditLoggingFilter extends OncePerRequestFilter {
    private static final Set<String> MUTATING = Set.of("POST", "PUT", "PATCH", "DELETE");
    private final AuditService audit;
    public AuditLoggingFilter(AuditService audit) { this.audit = audit; }
    @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
        try { chain.doFilter(request, response); }
        finally {
            String path = request.getRequestURI();
            if (MUTATING.contains(request.getMethod()) && path.startsWith("/api/") && !path.startsWith("/api/auth/login") && !path.startsWith("/api/auth/register")) {
                Authentication auth = SecurityContextHolder.getContext().getAuthentication();
                if (auth != null && auth.isAuthenticated() && auth.getName() != null && !"anonymousUser".equals(auth.getName())) {
                    try { audit.record(auth.getName(), request.getMethod(), path.substring(0, Math.min(path.length(), 255)), response.getStatus()); }
                    catch (RuntimeException ignored) { /* Audit failure must not break the user's business request. */ }
                }
            }
        }
    }
}
