package com.motorcare.controller;

import com.motorcare.model.Motor;
import com.motorcare.model.User;
import com.motorcare.repository.MotorRepository;
import com.motorcare.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Set;

@RestController
@RequestMapping("/api/motors")
public class MotorController {
    private static final Set<String> SORT_FIELDS = Set.of("createdAt", "name", "motorCode", "status");
    private final MotorRepository repo;
    private final UserRepository users;

    public MotorController(MotorRepository repo, UserRepository users) { this.repo = repo; this.users = users; }
    private User user(String email) { return users.findByEmailIgnoreCase(email).orElseThrow(); }
    private Motor owned(Long id, Long ownerId) {
        return repo.findByIdAndOwner_Id(id, ownerId).orElseThrow(() -> new java.util.NoSuchElementException("Motor not found"));
    }

    @GetMapping
    public Object all(org.springframework.security.core.Authentication auth,
            @RequestParam(required = false) Integer page, @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort, @RequestParam(required = false) String direction,
            @RequestParam(required = false) String q, @RequestParam(required = false) String status,
            @RequestParam(required = false) LocalDate from, @RequestParam(required = false) LocalDate to) {
        Long ownerId = user(auth.getName()).getId();
        boolean paged = page != null || size != null || sort != null || direction != null || q != null || status != null || from != null || to != null;
        if (!paged) return repo.findAllByOwner_IdOrderByCreatedAtDesc(ownerId);
        int current = page == null ? 0 : page, limit = size == null ? 20 : size;
        if (current < 0 || current > 100_000 || limit < 1 || limit > 100) throw new IllegalArgumentException("page must be non-negative and size must be between 1 and 100");
        if (from != null && to != null && from.isAfter(to)) throw new IllegalArgumentException("from must be on or before to");
        String state = status == null || status.isBlank() ? null : status.trim().toUpperCase(Locale.ROOT);
        if (state != null && !Set.of("ACTIVE", "INACTIVE", "MAINTENANCE", "WARNING", "CRITICAL").contains(state)) throw new IllegalArgumentException("Unsupported motor status");
        String field = sort == null || sort.isBlank() ? "createdAt" : sort;
        if (!SORT_FIELDS.contains(field)) throw new IllegalArgumentException("Unsupported motor sort field");
        Sort.Direction order = direction == null || direction.equalsIgnoreCase("desc") ? Sort.Direction.DESC :
                direction.equalsIgnoreCase("asc") ? Sort.Direction.ASC : null;
        if (order == null) throw new IllegalArgumentException("direction must be asc or desc");
        String query = q == null || q.isBlank() ? null : q.trim();
        if (query != null && query.length() > 100) throw new IllegalArgumentException("q cannot exceed 100 characters");
        LocalDateTime start = from == null ? null : from.atStartOfDay();
        LocalDateTime end = to == null ? null : to.plusDays(1).atStartOfDay().minusNanos(1);
        Page<Motor> result = repo.findOwnedFiltered(ownerId, state, start, end, query, PageRequest.of(current, limit, Sort.by(order, field)));
        return result;
    }

    @GetMapping("/{id}") public Motor one(@PathVariable Long id, org.springframework.security.core.Authentication auth) {
        return owned(id, user(auth.getName()).getId());
    }

    @PostMapping public ResponseEntity<?> create(@Valid @RequestBody Motor motor, org.springframework.security.core.Authentication auth) {
        User owner = user(auth.getName());
        String code = motor.getMotorCode() == null ? "" : motor.getMotorCode().trim();
        if (repo.findByMotorCodeIgnoreCaseAndOwner_Id(code, owner.getId()).isPresent())
            return ResponseEntity.badRequest().body(java.util.Map.of("message", "Motor code already exists in your workspace"));
        motor.setMotorCode(code);
        motor.setOwner(owner);
        return ResponseEntity.status(201).body(repo.save(motor));
    }

    @PutMapping("/{id}") public Motor update(@PathVariable Long id, @Valid @RequestBody Motor data,
            org.springframework.security.core.Authentication auth) {
        User owner = user(auth.getName());
        Motor motor = owned(id, owner.getId());
        String code = data.getMotorCode().trim();
        repo.findByMotorCodeIgnoreCaseAndOwner_Id(code, owner.getId()).filter(other -> !other.getId().equals(id))
                .ifPresent(other -> { throw new IllegalArgumentException("Motor code already exists in your workspace"); });
        motor.setName(data.getName().trim()); motor.setMotorCode(code); motor.setLocation(data.getLocation());
        motor.setManufacturer(data.getManufacturer()); motor.setModel(data.getModel());
        motor.setRatedPowerKw(data.getRatedPowerKw()); motor.setRatedVoltageV(data.getRatedVoltageV());
        motor.setRatedSpeedRpm(data.getRatedSpeedRpm()); motor.setStatus(data.getStatus());
        motor.setInstallationDate(data.getInstallationDate());
        return repo.save(motor);
    }

    @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable Long id, org.springframework.security.core.Authentication auth) {
        repo.delete(owned(id, user(auth.getName()).getId()));
        return ResponseEntity.noContent().build();
    }
}
