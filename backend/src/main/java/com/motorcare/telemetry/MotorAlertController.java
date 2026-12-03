package com.motorcare.telemetry;

import com.motorcare.model.User;
import com.motorcare.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/motor-alerts")
public class MotorAlertController {
    private final MotorAlertRepository alerts; private final UserRepository users;
    public MotorAlertController(MotorAlertRepository alerts,UserRepository users){this.alerts=alerts;this.users=users;}
    private User owner(Authentication auth){return users.findByEmailIgnoreCase(auth.getName()).orElseThrow(()->new java.util.NoSuchElementException("User not found"));}
    public record AlertView(Long id,Long motorId,String motorCode,String motorName,String type,String severity,String message,String metricName,Double measuredValue,Double thresholdValue,String status,java.time.LocalDateTime createdAt,java.time.LocalDateTime acknowledgedAt,java.time.LocalDateTime resolvedAt){}
    @GetMapping public List<AlertView> list(Authentication auth){return alerts.findTop100ByOwner_IdOrderByCreatedAtDesc(owner(auth).getId()).stream().map(a->new AlertView(a.getId(),a.getMotorId(),a.getMotorCode(),a.getMotorName(),a.getAlertType(),a.getSeverity(),a.getMessage(),a.getMetricName(),a.getMeasuredValue(),a.getThresholdValue(),a.getStatus(),a.getCreatedAt(),a.getAcknowledgedAt(),a.getResolvedAt())).toList();}
    @PatchMapping("/{id}/acknowledge") public ResponseEntity<Void> acknowledge(@PathVariable Long id,Authentication auth){MotorAlert a=alerts.findByIdAndOwner_Id(id,owner(auth).getId()).orElseThrow(()->new java.util.NoSuchElementException("Alert not found"));a.acknowledge();alerts.save(a);return ResponseEntity.noContent().build();}
}
