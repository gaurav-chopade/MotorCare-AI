package com.motorcare.telemetry;

import com.motorcare.model.Motor;
import com.motorcare.model.User;
import com.motorcare.repository.MaintenanceRepository;
import com.motorcare.repository.MotorRepository;
import com.motorcare.notification.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.List;
import java.util.Optional;
import static org.mockito.Mockito.*;

class MotorConditionServiceTest {
 private TelemetryRepository telemetry; private MotorRepository motors; private MotorAlertRepository alerts;
 private MaintenanceRepository maintenance; private MotorModelSignalRepository signals; private MotorConditionService service;
 private Motor motor; private User owner;
 @BeforeEach void setup(){telemetry=mock(TelemetryRepository.class);motors=mock(MotorRepository.class);alerts=mock(MotorAlertRepository.class);maintenance=mock(MaintenanceRepository.class);signals=mock(MotorModelSignalRepository.class);service=new MotorConditionService(telemetry,motors,alerts,maintenance,signals,mock(NotificationService.class),mock(TelemetryStreamService.class));ReflectionTestUtils.setField(service,"anomalyWarning",0.65);ReflectionTestUtils.setField(service,"anomalyCritical",0.80);ReflectionTestUtils.setField(service,"rulWarningHours",168.0);ReflectionTestUtils.setField(service,"rulCriticalHours",48.0);motor=mock(Motor.class);owner=mock(User.class);when(motor.getId()).thenReturn(10L);when(motor.getMotorCode()).thenReturn("M-10");when(owner.getId()).thenReturn(5L);when(maintenance.findByOwner_IdOrderByDueDateAsc(5L)).thenReturn(List.of());}
 @Test void criticalAnomalyCreatesAlertAndUrgentWorkOrder(){service.evaluateModelSignals(motor,owner,0.91,null);verify(alerts).save(any(MotorAlert.class));verify(maintenance).save(argThat(task->"CRITICAL".equals(task.getPriority())&&task.getTitle().startsWith("Automatic condition review")));verify(signals).save(any(MotorModelSignal.class));}
 @Test void lowRulCreatesWarningAndWorkOrder(){service.evaluateModelSignals(motor,owner,null,100.0);verify(alerts).save(argThat(a->"WARNING".equals(a.getSeverity())&&"RUL".equals(a.getAlertType())));verify(maintenance).save(argThat(task->"HIGH".equals(task.getPriority())));}
 @Test void healthySignalsResolveExistingAlertWithoutCreatingWorkOrder(){MotorAlert active=mock(MotorAlert.class);when(alerts.findTopByMotor_IdAndAlertTypeAndStatusInOrderByCreatedAtDesc(10L,"RUL",List.of("OPEN","ACKNOWLEDGED"))).thenReturn(Optional.of(active));service.evaluateModelSignals(motor,owner,null,300.0);verify(active).resolve();verify(maintenance,never()).save(any());}
 @Test void existingAutomaticWorkOrderIsNotDuplicated(){com.motorcare.model.Maintenance existing=mock(com.motorcare.model.Maintenance.class);when(existing.getMotor()).thenReturn(motor);when(existing.getTitle()).thenReturn("Automatic condition review — M-10");when(existing.getStatus()).thenReturn("OPEN");when(maintenance.findByOwner_IdOrderByDueDateAsc(5L)).thenReturn(List.of(existing));service.evaluateModelSignals(motor,owner,0.92,null);verify(maintenance,never()).save(any());}

}
