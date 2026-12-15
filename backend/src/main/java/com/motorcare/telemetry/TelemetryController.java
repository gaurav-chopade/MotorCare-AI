package com.motorcare.telemetry;

import com.motorcare.model.Motor;
import com.motorcare.model.User;
import com.motorcare.repository.MotorRepository;
import com.motorcare.repository.UserRepository;
import com.motorcare.repository.MaintenanceRepository;
import com.motorcare.model.Maintenance;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.core.Authentication;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/telemetry")
public class TelemetryController {
    private final TelemetryRepository telemetry;
    private final MotorRepository motors;
    private final UserRepository users;
    private final MotorConditionService conditions;
    private final MaintenanceRepository maintenance;
    private final MotorModelSignalRepository modelSignals;
    private final TelemetryStreamService streams;
    private final MotorAlertRepository alerts;
    public TelemetryController(TelemetryRepository telemetry, MotorRepository motors, UserRepository users, MotorConditionService conditions, MaintenanceRepository maintenance, MotorModelSignalRepository modelSignals, TelemetryStreamService streams, MotorAlertRepository alerts) {
        this.telemetry=telemetry; this.motors=motors; this.users=users; this.conditions=conditions; this.maintenance=maintenance; this.modelSignals=modelSignals; this.streams=streams; this.alerts=alerts;
    }
    public record ReadingRequest(@NotNull Long motorId,
        @NotNull @DecimalMin("-50.0") @DecimalMax("250.0") Double temperatureC,
        @NotNull @DecimalMin("0.0") @DecimalMax("1000.0") Double vibrationMmS,
        @NotNull @DecimalMin("0.0") @DecimalMax("100000.0") Double currentA,
        @NotNull @DecimalMin("0.0") @DecimalMax("100000.0") Double speedRpm,
        @DecimalMin("0.0") @DecimalMax("1000000.0") Double voltageV,
        LocalDateTime recordedAt) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MotorTelemetry ingest(@Valid @RequestBody ReadingRequest body, Authentication auth) {
        User owner=users.findByEmailIgnoreCase(auth.getName()).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        Motor motor=motors.findByIdAndOwner_Id(body.motorId(), owner.getId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Motor not found in your workspace"));
        LocalDateTime at=body.recordedAt()==null ? LocalDateTime.now() : body.recordedAt();
        if (at.isAfter(LocalDateTime.now().plusMinutes(5)) || at.isBefore(LocalDateTime.now().minusDays(30)))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "recordedAt must be within the last 30 days and not in the future");
        MotorTelemetry saved=telemetry.save(new MotorTelemetry(motor, body.temperatureC(), body.vibrationMmS(),
            body.currentA(), body.speedRpm(), body.voltageV(), at, "REST"));
        conditions.evaluateAndAlert(motor, owner, saved);
        streams.publishTelemetry(saved);
        return saved;
    }

    @GetMapping("/motors/{motorId}")
    public List<MotorTelemetry> motorHistory(@PathVariable Long motorId, @RequestParam(defaultValue="100") int limit, Authentication auth) {
        User owner=users.findByEmailIgnoreCase(auth.getName()).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (motors.findByIdAndOwner_Id(motorId, owner.getId()).isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Motor not found");
        return telemetry.findByMotor_IdAndMotor_Owner_IdOrderByRecordedAtDesc(motorId, owner.getId(), PageRequest.of(0, Math.max(1, Math.min(limit, 1000))));
    }

    @GetMapping("/recent")
    public List<MotorTelemetry> recent(@RequestParam(defaultValue="24") @Min(1) @Max(720) int hours, Authentication auth) {
        User owner=users.findByEmailIgnoreCase(auth.getName()).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        return telemetry.findByMotor_Owner_IdAndRecordedAtAfterOrderByRecordedAtDesc(owner.getId(), LocalDateTime.now().minusHours(hours), PageRequest.of(0, 1000));
    }

    public record PredictiveInsight(Long motorId,String motorCode,String motorName,int samples,
        String priority,String trend,String recommendation,Double temperatureChangeC,
        Double vibrationChangeMmS,Double currentChangeA,LocalDateTime latestReadingAt) {}

    @GetMapping("/predictive-insights")
    public List<PredictiveInsight> predictiveInsights(Authentication auth) {
        User owner=users.findByEmailIgnoreCase(auth.getName()).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        List<PredictiveInsight> result=new java.util.ArrayList<>();
        for (Motor motor : motors.findAllByOwner_IdOrderByCreatedAtDesc(owner.getId())) {
            List<MotorTelemetry> rows=telemetry.findByMotor_IdAndMotor_Owner_IdOrderByRecordedAtDesc(motor.getId(), owner.getId(), PageRequest.of(0,50));
            if (rows.size()<3) {
                result.add(new PredictiveInsight(motor.getId(),motor.getMotorCode(),motor.getName(),rows.size(),"INSUFFICIENT_DATA","NOT_ENOUGH_HISTORY","Collect at least three timestamped readings before reviewing a trend.",null,null,null,rows.isEmpty()?null:rows.get(0).getRecordedAt()));
                continue;
            }
            List<MotorTelemetry> ordered=new ArrayList<>(rows); ordered.sort(Comparator.comparing(MotorTelemetry::getRecordedAt));
            MotorTelemetry first=ordered.get(0), last=ordered.get(ordered.size()-1);
            double td=delta(first.getTemperatureC(),last.getTemperatureC()), vd=delta(first.getVibrationMmS(),last.getVibrationMmS()), cd=delta(first.getCurrentA(),last.getCurrentA());
            boolean tempRise=td>=5.0, vibRise=vd>=1.0, currentRise=cd>=Math.max(1.0, (first.getCurrentA()==null?0:first.getCurrentA())*0.15);
            String priority=(last.getTemperatureC()!=null&&last.getTemperatureC()>=90)||(last.getVibrationMmS()!=null&&last.getVibrationMmS()>=7.1)?"URGENT":(tempRise&&vibRise)||(vibRise&&currentRise)?"HIGH":(tempRise||vibRise||currentRise)?"MEDIUM":"LOW";
            String trend=(tempRise||vibRise||currentRise)?"DETERIORATING":"STABLE_OR_MIXED";
            String recommendation=priority.equals("URGENT")?"Review the active critical alert and arrange an engineering inspection promptly.":priority.equals("HIGH")?"Schedule a focused bearing, alignment and load inspection; compare against a known-good baseline.":priority.equals("MEDIUM")?"Increase monitoring frequency and inspect cooling, lubrication, mounting and load conditions.":"Continue routine monitoring and retain a representative baseline.";
            result.add(new PredictiveInsight(motor.getId(),motor.getMotorCode(),motor.getName(),rows.size(),priority,trend,recommendation,round(td),round(vd),round(cd),last.getRecordedAt()));
        }
        return result;
    }

    @PostMapping("/motors/{motorId}/maintenance-suggestion")
    @ResponseStatus(HttpStatus.CREATED)
    public Maintenance createMaintenanceSuggestion(@PathVariable Long motorId, Authentication auth) {
        User owner=users.findByEmailIgnoreCase(auth.getName()).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        Motor motor=motors.findByIdAndOwner_Id(motorId,owner.getId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Motor not found"));
        List<MotorTelemetry> rows=telemetry.findByMotor_IdAndMotor_Owner_IdOrderByRecordedAtDesc(motorId,owner.getId(),PageRequest.of(0,50));
        if(rows.size()<3) throw new ResponseStatusException(HttpStatus.CONFLICT,"At least three telemetry readings are required to generate a suggestion");
        boolean critical=rows.get(0).getTemperatureC()!=null&&rows.get(0).getTemperatureC()>=90 || rows.get(0).getVibrationMmS()!=null&&rows.get(0).getVibrationMmS()>=7.1;
        Maintenance task=new Maintenance(); task.setOwner(owner); task.setMotor(motor); task.setTitle("Predictive inspection — "+motor.getMotorCode());
        task.setDescription("Suggested from historical telemetry trend screening. Review temperature, vibration, current, bearing condition, lubrication, alignment and operating load. This is a recommendation for qualified engineering review, not an automated fault diagnosis.");
        task.setPriority(critical?"CRITICAL":"HIGH"); task.setDueDate(LocalDate.now().plusDays(critical?1:7));
        return maintenance.save(task);
    }
    private static double delta(Double first,Double last){return first==null||last==null?0:last-first;}
    private static Double round(double value){return Math.round(value*100.0)/100.0;}

    public record ModelSignalsRequest(@DecimalMin("0.0") @DecimalMax("1.0") Double anomalyScore, @DecimalMin("0.0") Double rulHours) {}

    public record ModelSignalView(Double anomalyScore, Double rulHours, String rulUnit, LocalDateTime recordedAt, String modelStatus) {}

    @GetMapping("/motors/{motorId}/model-signals")
    public List<ModelSignalView> modelSignals(@PathVariable Long motorId, Authentication auth) {
        User owner=users.findByEmailIgnoreCase(auth.getName()).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (motors.findByIdAndOwner_Id(motorId, owner.getId()).isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Motor not found");
        return modelSignals.findTop50ByMotor_IdAndOwner_IdOrderByRecordedAtDesc(motorId, owner.getId()).stream()
            .map(s -> new ModelSignalView(s.getAnomalyScore(), s.getRulHours(), s.getRulHours()==null?null:"hours", s.getRecordedAt(), s.getRulHours()==null?"ANOMALY_ONLY":"SAVED_RUL_SIGNAL"))
            .toList();
    }
    @PostMapping("/motors/{motorId}/model-signals")
    public org.springframework.http.ResponseEntity<Void> modelSignals(@PathVariable Long motorId, @Valid @RequestBody ModelSignalsRequest body, Authentication auth) {
        User owner=users.findByEmailIgnoreCase(auth.getName()).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        Motor motor=motors.findByIdAndOwner_Id(motorId,owner.getId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Motor not found"));
        if (body.anomalyScore()==null && body.rulHours()==null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Provide anomalyScore and/or rulHours");
        conditions.evaluateModelSignals(motor,owner,body.anomalyScore(),body.rulHours());
        return org.springframework.http.ResponseEntity.accepted().build();
    }

    @GetMapping("/health-summary")
    public MotorConditionService.HealthSummary healthSummary(Authentication auth) {
        User owner=users.findByEmailIgnoreCase(auth.getName()).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        return conditions.summary(owner);
    }

    public record HealthSummaryPage(List<MotorConditionService.HealthView> content, int page, int size,
            long totalElements, int totalPages, boolean first, boolean last, long openAlerts) {}

    @GetMapping("/health-summary/page")
    public HealthSummaryPage healthSummaryPage(@RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="20") int size, @RequestParam(defaultValue="createdAt") String sort,
            @RequestParam(defaultValue="desc") String direction, @RequestParam(required=false) String q,
            @RequestParam(required=false) String status, @RequestParam(required=false) LocalDate from,
            @RequestParam(required=false) LocalDate to, Authentication auth) {
        User owner=users.findByEmailIgnoreCase(auth.getName()).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if(page<0||page>100_000||size<1||size>100) throw new IllegalArgumentException("page must be non-negative and size must be between 1 and 100");
        if(from!=null&&to!=null&&from.isAfter(to)) throw new IllegalArgumentException("from must be on or before to");
        if(!java.util.Set.of("createdAt","name","motorCode","status").contains(sort)) throw new IllegalArgumentException("Unsupported motor sort field");
        Sort.Direction order=direction.equalsIgnoreCase("asc")?Sort.Direction.ASC:direction.equalsIgnoreCase("desc")?Sort.Direction.DESC:null;
        if(order==null) throw new IllegalArgumentException("direction must be asc or desc");
        String state=status==null||status.isBlank()?null:status.trim().toUpperCase(java.util.Locale.ROOT);
        if(state!=null&&!java.util.Set.of("ACTIVE","INACTIVE","MAINTENANCE","WARNING","CRITICAL").contains(state)) throw new IllegalArgumentException("Unsupported motor status");
        String query=q==null||q.isBlank()?null:q.trim(); if(query!=null&&query.length()>100) throw new IllegalArgumentException("q cannot exceed 100 characters");
        LocalDateTime start=from==null?null:from.atStartOfDay(),end=to==null?null:to.plusDays(1).atStartOfDay().minusNanos(1);
        Page<Motor> rows=motors.findOwnedFiltered(owner.getId(),state,start,end,query,PageRequest.of(page,size,Sort.by(order,sort)));
        List<MotorConditionService.HealthView> content=rows.getContent().stream().map(conditions::healthFor).toList();
        return new HealthSummaryPage(content,rows.getNumber(),rows.getSize(),rows.getTotalElements(),rows.getTotalPages(),rows.isFirst(),rows.isLast(),alerts.countByOwner_IdAndStatusIn(owner.getId(),List.of("OPEN","ACKNOWLEDGED")));
    }
}
