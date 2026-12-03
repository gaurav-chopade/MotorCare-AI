package com.motorcare.audit;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/api/admin/audit-events")
@PreAuthorize("hasRole('ADMIN')")
public class AuditController {
    private final AuditEventRepository repository;
    public AuditController(AuditEventRepository repository) { this.repository = repository; }
    @GetMapping public List<AuditEvent> recent() { return repository.findTop200ByOrderByCreatedAtDesc(); }
}
