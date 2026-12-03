package com.motorcare.audit;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "audit_events", indexes = {
    @Index(name = "idx_audit_created_at", columnList = "created_at"),
    @Index(name = "idx_audit_user_email", columnList = "user_email")
})
public class AuditEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "user_email", nullable = false, length = 180) private String userEmail;
    @Column(name = "http_method", nullable = false, length = 12) private String httpMethod;
    @Column(name = "request_path", nullable = false, length = 255) private String requestPath;
    @Column(name = "response_status", nullable = false) private Integer responseStatus;
    @Column(name = "created_at", nullable = false) private LocalDateTime createdAt = LocalDateTime.now();
    protected AuditEvent() {}
    public AuditEvent(String userEmail, String httpMethod, String requestPath, Integer responseStatus) {
        this.userEmail = userEmail; this.httpMethod = httpMethod; this.requestPath = requestPath; this.responseStatus = responseStatus;
    }
    public Long getId() { return id; }
    public String getUserEmail() { return userEmail; }
    public String getHttpMethod() { return httpMethod; }
    public String getRequestPath() { return requestPath; }
    public Integer getResponseStatus() { return responseStatus; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
