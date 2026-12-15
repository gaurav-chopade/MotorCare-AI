package com.motorcare.telemetry;

import com.motorcare.model.Motor;
import com.motorcare.model.User;
import com.motorcare.repository.MotorRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class MotorConditionService {
    private final TelemetryRepository telemetry; private final MotorRepository motors; private final MotorAlertRepository alerts; private final com.motorcare.repository.MaintenanceRepository maintenance; private final MotorModelSignalRepository modelSignals; private final com.motorcare.notification.NotificationService notifications; private final TelemetryStreamService streams;
    @Value("${motorcare.thresholds.temperature-warning:80}") private double tempWarning;
    @Value("${motorcare.thresholds.temperature-critical:90}") private double tempCritical;
    @Value("${motorcare.thresholds.vibration-warning:4.5}") private double vibrationWarning;
    @Value("${motorcare.thresholds.vibration-critical:7.1}") private double vibrationCritical;
    @Value("${motorcare.thresholds.current-warning:1.15}") private double currentMultiplierWarning;
    @Value("${motorcare.thresholds.current-critical:1.35}") private double currentMultiplierCritical;
    @Value("${motorcare.alerts.anomaly-warning:0.65}") private double anomalyWarning;
    @Value("${motorcare.alerts.anomaly-critical:0.80}") private double anomalyCritical;
    @Value("${motorcare.alerts.rul-warning-hours:168}") private double rulWarningHours;
    @Value("${motorcare.alerts.rul-critical-hours:48}") private double rulCriticalHours;
    public MotorConditionService(TelemetryRepository telemetry,MotorRepository motors,MotorAlertRepository alerts,com.motorcare.repository.MaintenanceRepository maintenance,MotorModelSignalRepository modelSignals,com.motorcare.notification.NotificationService notifications,TelemetryStreamService streams){this.telemetry=telemetry;this.motors=motors;this.alerts=alerts;this.maintenance=maintenance;this.modelSignals=modelSignals;this.notifications=notifications;this.streams=streams;}

    public record HealthView(Long motorId,String motorCode,String motorName,Integer healthScore,String condition,
        Double temperatureC,Double vibrationMmS,Double currentA,Double ratedCurrentA,java.time.LocalDateTime recordedAt,List<String> reasons){}
    public record HealthSummary(List<HealthView> motors,long healthy,long warning,long critical,long openAlerts){}

    @Transactional(readOnly=true)
    public HealthSummary summary(User owner){
        List<HealthView> views=motors.findAllByOwner_IdOrderByCreatedAtDesc(owner.getId()).stream().map(m->healthFor(m)).toList();
        return new HealthSummary(views,views.stream().filter(v->"HEALTHY".equals(v.condition())).count(),views.stream().filter(v->"WARNING".equals(v.condition())).count(),views.stream().filter(v->"CRITICAL".equals(v.condition())).count(),alerts.countByOwner_IdAndStatusIn(owner.getId(),List.of("OPEN","ACKNOWLEDGED")));
    }
    public HealthView healthFor(Motor motor){
        var rows=telemetry.findByMotor_IdAndMotor_Owner_IdOrderByRecordedAtDesc(motor.getId(),motor.getOwner().getId(),org.springframework.data.domain.PageRequest.of(0,1));
        if(rows.isEmpty()) return new HealthView(motor.getId(),motor.getMotorCode(),motor.getName(),null,"NO_DATA",null,null,null,null,null,List.of("No telemetry received yet"));
        MotorTelemetry r=rows.get(0); Evaluation e=evaluate(motor,r);
        return new HealthView(motor.getId(),motor.getMotorCode(),motor.getName(),e.score,e.condition,r.getTemperatureC(),r.getVibrationMmS(),r.getCurrentA(),ratedCurrent(motor),r.getRecordedAt(),e.reasons);
    }
    private Double ratedCurrent(Motor motor){ if(motor.getRatedPowerKw()==null||motor.getRatedVoltageV()==null||motor.getRatedPowerKw()<=0||motor.getRatedVoltageV()<=0)return null; return motor.getRatedPowerKw()*1000.0/(Math.sqrt(3)*motor.getRatedVoltageV()*0.85*0.9); }
    private record Evaluation(int score,String condition,List<String> reasons){}
    private Evaluation evaluate(Motor motor,MotorTelemetry r){
        int score=100; List<String> reasons=new ArrayList<>(); boolean critical=false;
        if(r.getTemperatureC()!=null){if(r.getTemperatureC()>=tempCritical){score-=45;critical=true;reasons.add("Temperature exceeds critical screening threshold");}else if(r.getTemperatureC()>=tempWarning){score-=20;reasons.add("Temperature exceeds warning screening threshold");}}
        if(r.getVibrationMmS()!=null){if(r.getVibrationMmS()>=vibrationCritical){score-=45;critical=true;reasons.add("Vibration exceeds critical screening threshold");}else if(r.getVibrationMmS()>=vibrationWarning){score-=20;reasons.add("Vibration exceeds warning screening threshold");}}
        Double rated=ratedCurrent(motor); if(rated!=null&&r.getCurrentA()!=null){if(r.getCurrentA()>=rated*currentMultiplierCritical){score-=35;critical=true;reasons.add("Current is above the critical estimated-load threshold");}else if(r.getCurrentA()>=rated*currentMultiplierWarning){score-=15;reasons.add("Current is above the warning estimated-load threshold");}}
        score=Math.max(0,score); String condition=critical||score<50?"CRITICAL":score<90?"WARNING":"HEALTHY";
        if(reasons.isEmpty())reasons.add("Latest reading is within configured screening thresholds"); return new Evaluation(score,condition,List.copyOf(reasons));
    }

    /** Applies configurable model-signal policies. Values must come from a model inference result,
     * not from a user-entered guess. The endpoint that accepts these signals is owner-scoped. */
    @Transactional
    public void evaluateModelSignals(Motor motor, User owner, Double anomalyScore, Double rulHours) {
        modelSignals.save(new MotorModelSignal(motor, owner, anomalyScore, rulHours));
        boolean critical = false, warning = false;
        if (anomalyScore != null) {
            if (!Double.isFinite(anomalyScore) || anomalyScore < 0 || anomalyScore > 1) throw new IllegalArgumentException("anomalyScore must be between 0 and 1");
            if (anomalyScore >= anomalyWarning) {
                String severity = anomalyScore >= anomalyCritical ? "CRITICAL" : "WARNING";
                upsertModelAlert(motor, owner, "ANOMALY_SCORE", severity,
                    "Isolation Forest anomaly score " + anomalyScore + " crossed the configured " + severity.toLowerCase() + " threshold.", anomalyScore, severity.equals("CRITICAL") ? anomalyCritical : anomalyWarning);
                critical |= severity.equals("CRITICAL"); warning = true;
            } else resolveModelAlert(motor, "ANOMALY_SCORE");
        }
        if (rulHours != null) {
            if (!Double.isFinite(rulHours) || rulHours < 0) throw new IllegalArgumentException("rulHours must be a non-negative finite value");
            if (rulHours <= rulWarningHours) {
                String severity = rulHours <= rulCriticalHours ? "CRITICAL" : "WARNING";
                upsertModelAlert(motor, owner, "RUL", severity,
                    "Estimated remaining useful life is " + rulHours + " hours; review maintenance planning.", rulHours, severity.equals("CRITICAL") ? rulCriticalHours : rulWarningHours);
                critical |= severity.equals("CRITICAL"); warning = true;
            } else resolveModelAlert(motor, "RUL");
        }
        if (critical || warning) createAutomaticWorkOrder(motor, owner, critical);
    }
    private void upsertModelAlert(Motor motor, User owner, String type, String severity, String message, Double value, Double threshold) {
        var active = alerts.findTopByMotor_IdAndAlertTypeAndStatusInOrderByCreatedAtDesc(motor.getId(), type, List.of("OPEN", "ACKNOWLEDGED"));
        if (active.isPresent()) {
            MotorAlert current = active.get();
            if (!current.getSeverity().equals(severity)) { current.resolve(); saveAlertStatus(current); saveNewAlert(new MotorAlert(motor, owner, type, severity, message, type, value, threshold)); }
        } else saveNewAlert(new MotorAlert(motor, owner, type, severity, message, type, value, threshold));
    }
    private void resolveModelAlert(Motor motor, String type) {
        alerts.findTopByMotor_IdAndAlertTypeAndStatusInOrderByCreatedAtDesc(motor.getId(), type, List.of("OPEN", "ACKNOWLEDGED")).ifPresent(a -> { a.resolve(); saveAlertStatus(a); });
    }
    private void createAutomaticWorkOrder(Motor motor, User owner, boolean critical) {
        boolean exists = maintenance.findByOwner_IdOrderByDueDateAsc(owner.getId()).stream()
            .anyMatch(t -> t.getMotor().getId().equals(motor.getId()) && t.getTitle().startsWith("Automatic condition review") && !List.of("COMPLETED", "CANCELLED").contains(t.getStatus().toUpperCase(Locale.ROOT)));
        if (!exists) { com.motorcare.model.Maintenance task = new com.motorcare.model.Maintenance(); task.setOwner(owner); task.setMotor(motor);
            task.setTitle("Automatic condition review — " + motor.getMotorCode());
            task.setDescription("Generated from configurable anomaly/RUL model policies. Validate model inputs and inspect using approved engineering procedures.");
            task.setPriority(critical ? "CRITICAL" : "HIGH"); task.setDueDate(java.time.LocalDate.now().plusDays(critical ? 1 : 7)); maintenance.save(task); }
    }

    @Transactional
    public void evaluateAndAlert(Motor motor,User owner,MotorTelemetry reading){
        Map<String,double[]> metrics=new LinkedHashMap<>();
        if(reading.getTemperatureC()!=null)metrics.put("TEMPERATURE",new double[]{reading.getTemperatureC(),tempWarning,tempCritical});
        if(reading.getVibrationMmS()!=null)metrics.put("VIBRATION",new double[]{reading.getVibrationMmS(),vibrationWarning,vibrationCritical});
        Double rated=ratedCurrent(motor); if(rated!=null&&reading.getCurrentA()!=null)metrics.put("CURRENT",new double[]{reading.getCurrentA(),rated*currentMultiplierWarning,rated*currentMultiplierCritical});
        boolean anyCritical=false; boolean anyWarning=false;
        for(var entry:metrics.entrySet()){
            String type=entry.getKey(); double[] v=entry.getValue(); boolean critical=v[0]>=v[2], warning=v[0]>=v[1];
            anyCritical |= critical; anyWarning |= warning;
            var active=alerts.findTopByMotor_IdAndAlertTypeAndStatusInOrderByCreatedAtDesc(motor.getId(),type,List.of("OPEN","ACKNOWLEDGED"));
            if(critical||warning){String severity=critical?"CRITICAL":"WARNING";String message=type+" reading is "+v[0]+"; configured "+severity.toLowerCase()+" threshold is "+(critical?v[2]:v[1])+".";
                if(active.isPresent()){MotorAlert a=active.get();if(!a.getSeverity().equals(severity)){a.resolve();saveAlertStatus(a);saveNewAlert(new MotorAlert(motor,owner,type,severity,message,type,v[0],critical?v[2]:v[1]));}}
                else saveNewAlert(new MotorAlert(motor,owner,type,severity,message,type,v[0],critical?v[2]:v[1]));
            } else active.ifPresent(a->{a.resolve();saveAlertStatus(a);});
        }
        if (anyCritical || anyWarning) createAutomaticWorkOrder(motor, owner, anyCritical);
    }

    private void saveNewAlert(MotorAlert alert) {
        MotorAlert saved = alerts.save(alert);
        if (saved != null && saved.getId() != null) {
            notifications.createAlertNotification(saved);
            streams.publishAlert(saved, "alert");
        }
    }

    private void saveAlertStatus(MotorAlert alert) {
        MotorAlert saved = alerts.save(alert);
        if (saved != null && saved.getId() != null) streams.publishAlert(saved, "alert-status");
    }
}
