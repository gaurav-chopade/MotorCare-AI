package com.motorcare.telemetry;

import com.motorcare.model.Motor;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "motor_telemetry", indexes = {
    @Index(name = "idx_telemetry_motor_time", columnList = "motor_id, recorded_at"),
    @Index(name = "idx_telemetry_recorded_at", columnList = "recorded_at")
})
public class MotorTelemetry {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "motor_id", nullable = false)
    private Motor motor;
    @Column(name = "temperature_c") private Double temperatureC;
    @Column(name = "vibration_mm_s") private Double vibrationMmS;
    @Column(name = "current_a") private Double currentA;
    @Column(name = "speed_rpm") private Double speedRpm;
    @Column(name = "voltage_v") private Double voltageV;
    @Column(name = "recorded_at", nullable = false) private LocalDateTime recordedAt;
    @Column(name = "source", nullable = false, length = 24) private String source = "REST";

    protected MotorTelemetry() {}
    public MotorTelemetry(Motor motor, Double temperatureC, Double vibrationMmS, Double currentA,
                          Double speedRpm, Double voltageV, LocalDateTime recordedAt, String source) {
        this.motor=motor; this.temperatureC=temperatureC; this.vibrationMmS=vibrationMmS;
        this.currentA=currentA; this.speedRpm=speedRpm; this.voltageV=voltageV;
        this.recordedAt=recordedAt; this.source=source;
    }
    public Long getId(){return id;} public Long getOwnerId(){return motor.getOwner().getId();} public Long getMotorId(){return motor.getId();}
    public Double getTemperatureC(){return temperatureC;} public Double getVibrationMmS(){return vibrationMmS;}
    public Double getCurrentA(){return currentA;} public Double getSpeedRpm(){return speedRpm;}
    public Double getVoltageV(){return voltageV;} public LocalDateTime getRecordedAt(){return recordedAt;}
    public String getSource(){return source;}
}
