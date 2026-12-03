package com.motorcare.telemetry;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface MotorModelSignalRepository extends JpaRepository<MotorModelSignal,Long>{List<MotorModelSignal> findTop50ByMotor_IdAndOwner_IdOrderByRecordedAtDesc(Long motorId,Long ownerId);}
