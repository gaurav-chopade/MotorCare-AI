package com.motorcare.controller;

import com.motorcare.model.Maintenance;
import com.motorcare.model.Motor;
import com.motorcare.model.User;
import com.motorcare.repository.MaintenanceRepository;
import com.motorcare.repository.MotorRepository;
import com.motorcare.repository.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

@RestController
@RequestMapping("/api/maintenance")
public class MaintenanceController {
    private static final Set<String> STATUSES = Set.of("OPEN", "IN_PROGRESS", "COMPLETED", "CANCELLED");
    private static final Set<String> PRIORITIES = Set.of("LOW", "MEDIUM", "HIGH", "CRITICAL");
    private static final Set<String> SORT_FIELDS = Set.of("dueDate", "createdAt", "title", "priority", "status");

    private final MaintenanceRepository tasks;
    private final MotorRepository motors;
    private final UserRepository users;

    public MaintenanceController(MaintenanceRepository tasks, MotorRepository motors, UserRepository users) {
        this.tasks = tasks;
        this.motors = motors;
        this.users = users;
    }

    public record MaintenanceRequest(@NotNull Long motorId, @NotBlank @Size(max = 255) String title,
            @Size(max = 5000) String description,
            @Pattern(regexp = "LOW|MEDIUM|HIGH|CRITICAL") String priority, LocalDate dueDate) {}
    public record StatusRequest(@NotBlank @Pattern(regexp = "OPEN|IN_PROGRESS|COMPLETED|CANCELLED") String status) {}

    private User owner(Authentication auth) {
        return users.findByEmailIgnoreCase(auth.getName())
                .orElseThrow(() -> new java.util.NoSuchElementException("User not found"));
    }

    /** Unfiltered requests retain the original array response for existing screens. */
    @GetMapping
    public Object all(Authentication auth, @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size, @RequestParam(required = false) String sort,
            @RequestParam(required = false) String direction, @RequestParam(required = false) String q,
            @RequestParam(required = false) String status, @RequestParam(required = false) Long motorId,
            @RequestParam(required = false) LocalDate from, @RequestParam(required = false) LocalDate to) {
        User user = owner(auth);
        boolean paged = page != null || size != null || sort != null || direction != null || q != null ||
                status != null || motorId != null || from != null || to != null;
        if (!paged) return tasks.findByOwner_IdOrderByDueDateAsc(user.getId());
        int p = page == null ? 0 : page;
        int n = size == null ? 20 : size;
        if (p < 0 || p > 100_000 || n < 1 || n > 100) throw new IllegalArgumentException("page must be non-negative and size must be between 1 and 100");
        if (from != null && to != null && from.isAfter(to)) throw new IllegalArgumentException("from must be on or before to");
        String selectedStatus = normalize(status);
        if (selectedStatus != null && !STATUSES.contains(selectedStatus)) throw new IllegalArgumentException("Unsupported maintenance status");
        String sortField = sort == null || sort.isBlank() ? "dueDate" : sort;
        if (!SORT_FIELDS.contains(sortField)) throw new IllegalArgumentException("Unsupported maintenance sort field");
        Sort.Direction order = direction == null || direction.equalsIgnoreCase("asc") ? Sort.Direction.ASC :
                direction.equalsIgnoreCase("desc") ? Sort.Direction.DESC : null;
        if (order == null) throw new IllegalArgumentException("direction must be asc or desc");
        String query = q == null || q.isBlank() ? null : q.trim();
        if (query != null && query.length() > 100) throw new IllegalArgumentException("q cannot exceed 100 characters");
        Page<Maintenance> result = tasks.findOwnedFiltered(user.getId(), motorId, selectedStatus, from, to, query,
                PageRequest.of(p, n, Sort.by(order, sortField)));
        return result;
    }

    @GetMapping("/motors/{motorId}")
    public List<Maintenance> byMotor(@PathVariable Long motorId, Authentication auth) {
        User user = owner(auth);
        if (motors.findByIdAndOwner_Id(motorId, user.getId()).isEmpty())
            throw new java.util.NoSuchElementException("Motor not found");
        return tasks.findByOwner_IdAndMotor_IdOrderByDueDateAsc(user.getId(), motorId);
    }

    @GetMapping(value = "/export.csv", produces = "text/csv")
    public ResponseEntity<String> export(Authentication auth) {
        var rows = tasks.findByOwner_IdOrderByDueDateAsc(owner(auth).getId());
        StringBuilder csv = new StringBuilder("id,motorCode,title,priority,status,dueDate,createdAt\n");
        for (Maintenance task : rows) csv.append(task.getId()).append(',')
                .append(quote(task.getMotor().getMotorCode())).append(',').append(quote(task.getTitle())).append(',')
                .append(quote(task.getPriority())).append(',').append(quote(task.getStatus())).append(',')
                .append(quote(task.getDueDate() == null ? "" : task.getDueDate().toString())).append(',')
                .append(quote(task.getCreatedAt() == null ? "" : task.getCreatedAt().toString())).append('\n');
        return ResponseEntity.ok().header("Content-Disposition", "attachment; filename=motorcare-maintenance.csv").body(csv.toString());
    }

    @PostMapping
    public ResponseEntity<Maintenance> create(@Valid @RequestBody MaintenanceRequest body, Authentication auth) {
        User user = owner(auth);
        Motor motor = motors.findByIdAndOwner_Id(body.motorId(), user.getId())
                .orElseThrow(() -> new java.util.NoSuchElementException("Motor not found in your workspace"));
        Maintenance task = new Maintenance();
        task.setOwner(user);
        apply(task, motor, body);
        return ResponseEntity.status(201).body(tasks.save(task));
    }

    @PutMapping("/{id}")
    public Maintenance update(@PathVariable Long id, @Valid @RequestBody MaintenanceRequest body, Authentication auth) {
        User user = owner(auth);
        Maintenance task = tasks.findByIdAndOwner_Id(id, user.getId())
                .orElseThrow(() -> new java.util.NoSuchElementException("Task not found"));
        Motor motor = motors.findByIdAndOwner_Id(body.motorId(), user.getId())
                .orElseThrow(() -> new java.util.NoSuchElementException("Motor not found in your workspace"));
        apply(task, motor, body);
        return tasks.save(task);
    }

    @PatchMapping("/{id}/status")
    public Maintenance status(@PathVariable Long id, @Valid @RequestBody StatusRequest body, Authentication auth) {
        Maintenance task = findOwned(id, auth);
        String status = body.status();
        task.setStatus(status);
        task.setCompletedAt(status.equals("COMPLETED") ? LocalDateTime.now() : null);
        return tasks.save(task);
    }

    @PatchMapping("/{id}/cancel")
    public ResponseEntity<Void> cancel(@PathVariable Long id, Authentication auth) {
        Maintenance task = findOwned(id, auth);
        if (task.getStatus().equals("COMPLETED")) throw new IllegalArgumentException("Completed maintenance cannot be cancelled");
        task.setStatus("CANCELLED");
        task.setCompletedAt(null);
        tasks.save(task);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, Authentication auth) {
        tasks.delete(findOwned(id, auth));
        return ResponseEntity.noContent().build();
    }

    private Maintenance findOwned(Long id, Authentication auth) {
        return tasks.findByIdAndOwner_Id(id, owner(auth).getId())
                .orElseThrow(() -> new java.util.NoSuchElementException("Task not found"));
    }

    private void apply(Maintenance task, Motor motor, MaintenanceRequest body) {
        task.setMotor(motor);
        task.setTitle(body.title().trim());
        task.setDescription(body.description());
        String priority = body.priority() == null ? "MEDIUM" : body.priority().toUpperCase(Locale.ROOT);
        if (!PRIORITIES.contains(priority)) throw new IllegalArgumentException("Unsupported maintenance priority");
        task.setPriority(priority);
        task.setDueDate(body.dueDate());
    }

    private static String normalize(String value) { return value == null || value.isBlank() ? null : value.trim().toUpperCase(Locale.ROOT); }
    private static String quote(String value) { return "\"" + Objects.toString(value, "").replace("\"", "\"\"") + "\""; }
}
