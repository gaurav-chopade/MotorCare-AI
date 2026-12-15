package com.motorcare.audit;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Set;

@RestController
@RequestMapping("/api/admin/audit-events")
@PreAuthorize("hasRole('ADMIN')")
public class AuditController {
    private static final Set<String> SORT_FIELDS = Set.of("createdAt", "userEmail", "httpMethod", "responseStatus");
    private final AuditEventRepository repository;

    public AuditController(AuditEventRepository repository) { this.repository = repository; }

    @GetMapping
    public Object recent(@RequestParam(required = false) Integer page, @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort, @RequestParam(required = false) String direction,
            @RequestParam(required = false) String q, @RequestParam(required = false) String userEmail,
            @RequestParam(required = false) String method, @RequestParam(required = false) Integer status,
            @RequestParam(required = false) LocalDate from, @RequestParam(required = false) LocalDate to) {
        boolean paged = page != null || size != null || sort != null || direction != null || q != null || userEmail != null || method != null || status != null || from != null || to != null;
        if (!paged) return repository.findTop200ByOrderByCreatedAtDesc();
        int current = page == null ? 0 : page, limit = size == null ? 50 : size;
        if (current < 0 || current > 100_000 || limit < 1 || limit > 200) throw new IllegalArgumentException("page must be non-negative and size must be between 1 and 200");
        if (from != null && to != null && from.isAfter(to)) throw new IllegalArgumentException("from must be on or before to");
        String field = sort == null || sort.isBlank() ? "createdAt" : sort;
        if (!SORT_FIELDS.contains(field)) throw new IllegalArgumentException("Unsupported audit sort field");
        Sort.Direction order = direction == null || direction.equalsIgnoreCase("desc") ? Sort.Direction.DESC : direction.equalsIgnoreCase("asc") ? Sort.Direction.ASC : null;
        if (order == null) throw new IllegalArgumentException("direction must be asc or desc");
        String query = q == null || q.isBlank() ? null : q.trim();
        String account = userEmail == null || userEmail.isBlank() ? null : userEmail.trim();
        String verb = method == null || method.isBlank() ? null : method.trim().toUpperCase(Locale.ROOT);
        if (query != null && query.length() > 100 || account != null && account.length() > 180) throw new IllegalArgumentException("Search input is too long");
        if (verb != null && !Set.of("GET", "POST", "PUT", "PATCH", "DELETE").contains(verb)) throw new IllegalArgumentException("Unsupported HTTP method filter");
        if (status != null && (status < 100 || status > 599)) throw new IllegalArgumentException("HTTP status must be between 100 and 599");
        LocalDateTime start = from == null ? null : from.atStartOfDay(), end = to == null ? null : to.plusDays(1).atStartOfDay().minusNanos(1);
        Page<AuditEvent> result = repository.findFiltered(account, verb, status, start, end, query, PageRequest.of(current, limit, Sort.by(order, field)));
        return result;
    }
}
