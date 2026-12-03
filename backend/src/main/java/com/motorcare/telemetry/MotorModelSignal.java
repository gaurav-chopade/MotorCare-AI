package com.motorcare.telemetry;
import com.motorcare.model.Motor;
import com.motorcare.model.User;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity @Table(name="motor_model_signals",indexes={@Index(name="idx_model_signal_motor_time",columnList="motor_id,recorded_at")})
public class MotorModelSignal {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="motor_id",nullable=false) private Motor motor;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="owner_id",nullable=false) private User owner;
 @Column(name="anomaly_score") private Double anomalyScore;
 @Column(name="rul_hours") private Double rulHours;
 @Column(name="recorded_at",nullable=false) private LocalDateTime recordedAt=LocalDateTime.now();
 protected MotorModelSignal(){}
 public MotorModelSignal(Motor motor,User owner,Double anomalyScore,Double rulHours){this.motor=motor;this.owner=owner;this.anomalyScore=anomalyScore;this.rulHours=rulHours;}
 public Long getId(){return id;} public Double getAnomalyScore(){return anomalyScore;} public Double getRulHours(){return rulHours;} public LocalDateTime getRecordedAt(){return recordedAt;}
}
