package com.motorcare.controller;

import com.motorcare.repository.AnalysisRepository;
import com.motorcare.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/analyses")
public class AnalysisHistoryController {
    private static final Set<String> SORT_FIELDS = Set.of("createdAt", "totalRows", "overallStatus", "sourceFile");
    private final AnalysisRepository repo;
    private final UserRepository users;

    public AnalysisHistoryController(AnalysisRepository repo, UserRepository users) { this.repo = repo; this.users = users; }
    private Long uid(Authentication auth) { return users.findByEmailIgnoreCase(auth.getName()).orElseThrow().getId(); }

    @GetMapping
    public Object all(Authentication auth, @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size, @RequestParam(required = false) String sort,
            @RequestParam(required = false) String direction, @RequestParam(required = false) String q,
            @RequestParam(required = false) String status, @RequestParam(required = false) Long motorId,
            @RequestParam(required = false) LocalDate from, @RequestParam(required = false) LocalDate to) {
        Long ownerId = uid(auth);
        boolean paged = page != null || size != null || sort != null || direction != null || q != null || status != null || motorId != null || from != null || to != null;
        if (!paged) return repo.findTop100ByOwner_IdOrderByCreatedAtDesc(ownerId);
        int current = page == null ? 0 : page, limit = size == null ? 20 : size;
        if (current < 0 || current > 100_000 || limit < 1 || limit > 100) throw new IllegalArgumentException("page must be non-negative and size must be between 1 and 100");
        if (from != null && to != null && from.isAfter(to)) throw new IllegalArgumentException("from must be on or before to");
        String field = sort == null || sort.isBlank() ? "createdAt" : sort;
        if (!SORT_FIELDS.contains(field)) throw new IllegalArgumentException("Unsupported analysis sort field");
        Sort.Direction order = direction == null || direction.equalsIgnoreCase("desc") ? Sort.Direction.DESC : direction.equalsIgnoreCase("asc") ? Sort.Direction.ASC : null;
        if (order == null) throw new IllegalArgumentException("direction must be asc or desc");
        String selectedStatus = status == null || status.isBlank() ? null : status.trim().toUpperCase(Locale.ROOT);
        if (selectedStatus != null && !Set.of("HEALTHY", "WARNING", "CRITICAL", "RUL_ESTIMATE").contains(selectedStatus)) throw new IllegalArgumentException("Unsupported analysis status");
        String query = q == null || q.isBlank() ? null : q.trim();
        if (query != null && query.length() > 100) throw new IllegalArgumentException("q cannot exceed 100 characters");
        LocalDateTime start = from == null ? null : from.atStartOfDay();
        LocalDateTime end = to == null ? null : to.plusDays(1).atStartOfDay().minusNanos(1);
        Page<?> result = repo.findOwnedFiltered(ownerId, motorId, selectedStatus, start, end, query,
                PageRequest.of(current, limit, Sort.by(order, field)));
        return result;
    }

    @GetMapping("/{id}")
    public Object one(@PathVariable Long id, Authentication auth) {
        return repo.findByIdAndOwner_Id(id, uid(auth)).orElseThrow(() -> new NoSuchElementException("Analysis not found"));
    }

    @GetMapping(value = "/export.csv", produces = "text/csv")
    public ResponseEntity<String> export(Authentication auth) {
        var rows = repo.findTop100ByOwner_IdOrderByCreatedAtDesc(uid(auth));
        StringBuilder csv = new StringBuilder("id,createdAt,sourceFile,totalRows,healthy,warning,critical,overallStatus,modelName\n");
        for (var row : rows) csv.append(row.getId()).append(',').append(quote(row.getCreatedAt() == null ? "" : row.getCreatedAt().toString())).append(',')
                .append(quote(row.getSourceFile())).append(',').append(row.getTotalRows()).append(',').append(row.getHealthyCount()).append(',')
                .append(row.getWarningCount()).append(',').append(row.getCriticalCount()).append(',').append(quote(row.getOverallStatus())).append(',')
                .append(quote(row.getModelName())).append('\n');
        return ResponseEntity.ok().header("Content-Disposition", "attachment; filename=motorcare-analyses.csv").body(csv.toString());
    }

    @GetMapping("/analytics")
    public Map<String, Object> analytics(Authentication auth) {
        var rows = repo.findTop100ByOwner_IdOrderByCreatedAtDesc(uid(auth));
        long healthy = 0, warning = 0, critical = 0, totalRows = 0;
        Map<String, Long> statusCounts = new LinkedHashMap<>(); statusCounts.put("HEALTHY", 0L); statusCounts.put("WARNING", 0L); statusCounts.put("CRITICAL", 0L);
        Map<String, Long> daily = new TreeMap<>();
        for (var row : rows) {
            healthy += Objects.requireNonNullElse(row.getHealthyCount(), 0); warning += Objects.requireNonNullElse(row.getWarningCount(), 0);
            critical += Objects.requireNonNullElse(row.getCriticalCount(), 0); totalRows += Objects.requireNonNullElse(row.getTotalRows(), 0);
            String value = Objects.toString(row.getOverallStatus(), "UNKNOWN"); statusCounts.put(value, statusCounts.getOrDefault(value, 0L) + 1);
            if (row.getCreatedAt() != null) daily.merge(row.getCreatedAt().toLocalDate().toString(), 1L, Long::sum);
        }
        List<Map<String, Object>> trend = daily.entrySet().stream().map(entry -> Map.<String, Object>of("date", entry.getKey(), "runs", entry.getValue())).toList();
        Map<String, Object> output = new LinkedHashMap<>(); output.put("recordsAnalyzed", rows.size()); output.put("totalSensorRows", totalRows);
        output.put("healthyReadings", healthy); output.put("warningReadings", warning); output.put("criticalReadings", critical);
        output.put("statusDistribution", statusCounts); output.put("dailyTrend", trend);
        output.put("averageRowsPerRun", rows.isEmpty() ? 0 : Math.round((double) totalRows / rows.size() * 100.0) / 100.0);
        output.put("scope", "Latest 100 analysis records for the signed-in user"); return output;
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id, Authentication auth) {
        var row = repo.findByIdAndOwner_Id(id, uid(auth)).orElseThrow(() -> new NoSuchElementException("Analysis not found"));
        repo.delete(row);
    }

    private static String quote(String value) { return "\"" + Objects.toString(value, "").replace("\"", "\"\"") + "\""; }
}
