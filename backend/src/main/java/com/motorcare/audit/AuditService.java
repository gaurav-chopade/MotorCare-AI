package com.motorcare.audit;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {
    private final AuditEventRepository repository;
    public AuditService(AuditEventRepository repository) { this.repository = repository; }
    @Transactional
    public void record(String email, String method, String path, int status) {
        repository.save(new AuditEvent(email, method, path, status));
    }
}
