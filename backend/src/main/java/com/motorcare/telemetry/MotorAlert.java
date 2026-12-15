package com.motorcare.telemetry;

import com.motorcare.model.Motor;
import com.motorcare.model.User;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="motor_alerts", indexes={
    @Index(name="idx_motor_alert_owner_created", columnList="owner_id, created_at"),
    @Index(name="idx_motor_alert_motor_status", columnList="motor_id, status")
})
public class MotorAlert {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="motor_id", nullable=false) private Motor motor;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="owner_id", nullable=false) private User owner;
    @Column(name="alert_type", nullable=false, length=32) private String alertType;
    @Column(nullable=false, length=16) private String severity;
    @Column(nullable=false, length=500) private String message;
    @Column(name="metric_name", nullable=false, length=32) private String metricName;
    @Column(name="measured_value", nullable=false) private Double measuredValue;
    @Column(name="threshold_value", nullable=false) private Double thresholdValue;
    @Column(nullable=false, length=16) private String status="OPEN";
    @Column(name="created_at", nullable=false) private LocalDateTime createdAt=LocalDateTime.now();
    @Column(name="acknowledged_at") private LocalDateTime acknowledgedAt;
    @Column(name="resolved_at") private LocalDateTime resolvedAt;
    protected MotorAlert() {}
    public MotorAlert(Motor motor, User owner, String type, String severity, String message, String metric, Double value, Double threshold) {
        this.motor=motor; this.owner=owner; this.alertType=type; this.severity=severity; this.message=message;
        this.metricName=metric; this.measuredValue=value; this.thresholdValue=threshold;
    }
    public void acknowledge(){ if("OPEN".equals(status)){status="ACKNOWLEDGED"; acknowledgedAt=LocalDateTime.now();} }
    public void resolve(){ if(!"RESOLVED".equals(status)){status="RESOLVED";resolvedAt=LocalDateTime.now();} }
    public Long getId(){return id;} public User getOwner(){return owner;} public Long getOwnerId(){return owner.getId();} public Long getMotorId(){return motor.getId();}
    public String getMotorCode(){return motor.getMotorCode();} public String getMotorName(){return motor.getName();}
    public String getAlertType(){return alertType;} public String getSeverity(){return severity;} public String getMessage(){return message;}
    public String getMetricName(){return metricName;} public Double getMeasuredValue(){return measuredValue;} public Double getThresholdValue(){return thresholdValue;}
    public String getStatus(){return status;} public LocalDateTime getCreatedAt(){return createdAt;} public LocalDateTime getAcknowledgedAt(){return acknowledgedAt;} public LocalDateTime getResolvedAt(){return resolvedAt;}
}
