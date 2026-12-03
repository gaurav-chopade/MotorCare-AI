package com.motorcare.telemetry;

import com.motorcare.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import java.util.concurrent.CompletableFuture;

@RestController @RequestMapping("/api/telemetry")
public class TelemetryStreamController {
 private final TelemetryRepository telemetry; private final UserRepository users; private final MotorAlertRepository alerts;
 public TelemetryStreamController(TelemetryRepository telemetry,UserRepository users,MotorAlertRepository alerts){this.telemetry=telemetry;this.users=users;this.alerts=alerts;}
 @GetMapping(value="/stream",produces=MediaType.TEXT_EVENT_STREAM_VALUE)
 public SseEmitter stream(org.springframework.security.core.Authentication auth,@RequestParam(defaultValue="-1") long lastTelemetryId,@RequestParam(defaultValue="-1") long lastAlertId){
  Long ownerId=users.findByEmailIgnoreCase(auth.getName()).orElseThrow().getId();
  SseEmitter emitter=new SseEmitter(300_000L);
  CompletableFuture.runAsync(()->{long telemetryCursor=lastTelemetryId,alertCursor=lastAlertId;java.util.Map<Long,String> statusSeen=new java.util.HashMap<>();try{
   var initialAlerts=alerts.findTop100ByOwner_IdOrderByCreatedAtDesc(ownerId);
   if(alertCursor<0)alertCursor=initialAlerts.stream().map(MotorAlert::getId).filter(java.util.Objects::nonNull).mapToLong(Long::longValue).max().orElse(-1L);
   initialAlerts.forEach(a->statusSeen.put(a.getId(),a.getStatus()));
   while(true){
    var rows=telemetry.findByMotor_Owner_IdAndRecordedAtAfterOrderByRecordedAtDesc(ownerId,java.time.LocalDateTime.now().minusMinutes(10),PageRequest.of(0,100));
    for(var row:rows.stream().sorted(java.util.Comparator.comparing(MotorTelemetry::getId)).toList()) if(row.getId()>telemetryCursor){emitter.send(SseEmitter.event().name("telemetry").id("t-"+row.getId()).data(new TelemetryEvent(row.getId(),row.getMotorId(),row.getTemperatureC(),row.getVibrationMmS(),row.getCurrentA(),row.getSpeedRpm(),row.getVoltageV(),row.getRecordedAt(),row.getSource())));telemetryCursor=row.getId();}
    for(var a:alerts.findTop100ByOwner_IdOrderByCreatedAtDesc(ownerId).stream().sorted(java.util.Comparator.comparing(MotorAlert::getCreatedAt)).toList()) if(a.getId()!=null){
     String previous=statusSeen.get(a.getId());boolean isNew=a.getId()>alertCursor;boolean statusChanged=previous!=null&&!previous.equals(a.getStatus());
     if(isNew||statusChanged){String eventName=isNew?"alert":"alert-status";emitter.send(SseEmitter.event().name(eventName).id("a-"+a.getId()).data(new AlertEvent(a.getId(),a.getMotorId(),a.getMotorCode(),a.getSeverity(),a.getMessage(),a.getStatus(),a.getCreatedAt())));}
     statusSeen.put(a.getId(),a.getStatus());if(isNew)alertCursor=Math.max(alertCursor,a.getId());
    }
    Thread.sleep(2000L);
   }
  }catch(InterruptedException e){Thread.currentThread().interrupt();emitter.complete();}catch(Exception e){emitter.complete();}});
  emitter.onTimeout(emitter::complete); return emitter;
 }
 public record TelemetryEvent(Long id,Long motorId,Double temperatureC,Double vibrationMmS,Double currentA,Double speedRpm,Double voltageV,java.time.LocalDateTime recordedAt,String source){}
 public record AlertEvent(Long id,Long motorId,String motorCode,String severity,String message,String status,java.time.LocalDateTime createdAt){}
}
