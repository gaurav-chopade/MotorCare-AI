package com.motorcare.report;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfWriter;
import com.motorcare.repository.*;
import com.motorcare.telemetry.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;

@RestController @RequestMapping("/api/reports")
public class FleetDiagnosticPdfController {
 private final UserRepository users; private final MotorRepository motors; private final TelemetryRepository telemetry;
 private final MotorAlertRepository alerts; private final MotorModelSignalRepository signals; private final AnalysisRepository analyses; private final MotorConditionService conditions;
 public FleetDiagnosticPdfController(UserRepository users,MotorRepository motors,TelemetryRepository telemetry,MotorAlertRepository alerts,MotorModelSignalRepository signals,AnalysisRepository analyses,MotorConditionService conditions){this.users=users;this.motors=motors;this.telemetry=telemetry;this.alerts=alerts;this.signals=signals;this.analyses=analyses;this.conditions=conditions;}
 @GetMapping(value="/fleet-diagnostics.pdf",produces=MediaType.APPLICATION_PDF_VALUE)
 public ResponseEntity<byte[]> report(Authentication auth){
  var owner=users.findByEmailIgnoreCase(auth.getName()).orElseThrow();Long ownerId=owner.getId();
  try(ByteArrayOutputStream out=new ByteArrayOutputStream()){
   Document doc=new Document(PageSize.A4,38,38,42,42);PdfWriter.getInstance(doc,out);doc.open();
   doc.add(new Paragraph("MotorCare AI — Fleet Diagnostics & RUL Report",FontFactory.getFont(FontFactory.HELVETICA_BOLD,17)));
   doc.add(new Paragraph("Confidential account report | Generated "+java.time.LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm"))));
   doc.add(new Paragraph("This report is a condition-screening aid. RUL values are research estimates supplied by the separately trained RUL workflow and are not a guarantee of failure time."));
   var fleet=motors.findAllByOwner_IdOrderByCreatedAtDesc(ownerId);
   var healthByMotor=conditions.summary(owner).motors().stream().collect(java.util.stream.Collectors.toMap(MotorConditionService.HealthView::motorId,v->v));
   doc.add(new Paragraph("\nFleet summary: "+fleet.size()+" registered motors | "+analyses.findTop100ByOwner_IdOrderByCreatedAtDesc(ownerId).size()+" recent analysis records"));
   for(var motor:fleet){
    doc.add(new Paragraph("\nMotor: "+safe(motor.getMotorCode())+" — "+safe(motor.getName()),FontFactory.getFont(FontFactory.HELVETICA_BOLD,12)));
    var health=healthByMotor.get(motor.getId());if(health!=null){doc.add(new Paragraph("Health screening: "+health.condition()+" | score: "+(health.healthScore()==null?"n/a":health.healthScore()+"/100")));for(String reason:health.reasons())doc.add(new Paragraph("  Screening reason: "+safe(reason)));}
    var rows=telemetry.findByMotor_IdAndMotor_Owner_IdOrderByRecordedAtDesc(motor.getId(),ownerId,PageRequest.of(0,50));
    doc.add(new Paragraph("Telemetry samples in report: "+rows.size()));
    if(!rows.isEmpty()){
     var latest=rows.get(0);doc.add(new Paragraph("Latest reading: "+latest.getRecordedAt()+" | Temp "+n(latest.getTemperatureC())+" °C | Vibration "+n(latest.getVibrationMmS())+" mm/s | Current "+n(latest.getCurrentA())+" A | Speed "+n(latest.getSpeedRpm())+" rpm"));
     doc.add(new Paragraph("Recent trend (oldest to newest; maximum 12 points):"));
     for(var r:rows.stream().limit(12).sorted(java.util.Comparator.comparing(MotorTelemetry::getRecordedAt)).toList()) doc.add(new Paragraph("  "+r.getRecordedAt()+" — T="+n(r.getTemperatureC())+" °C, V="+n(r.getVibrationMmS())+" mm/s, I="+n(r.getCurrentA())+" A"));
    } else doc.add(new Paragraph("No persisted telemetry readings available."));
    var ms=signals.findTop50ByMotor_IdAndOwner_IdOrderByRecordedAtDesc(motor.getId(),ownerId);
    if(!ms.isEmpty()) for(var signal:ms.stream().limit(10).toList()) doc.add(new Paragraph("Model signal "+signal.getRecordedAt()+": anomaly score="+n(signal.getAnomalyScore())+", RUL="+n(signal.getRulHours())+" hours"));
    else doc.add(new Paragraph("RUL forecast: no per-motor RUL model signal has been submitted. Train and run the RUL model on labelled run-to-failure data, then submit the resulting estimate to the motor model-signals endpoint."));
    var motorAlerts=alerts.findTop100ByOwner_IdOrderByCreatedAtDesc(ownerId).stream().filter(a->a.getMotorId().equals(motor.getId())).limit(10).toList();
    doc.add(new Paragraph("Fault / alert history (latest "+motorAlerts.size()+"):"));
    if(motorAlerts.isEmpty())doc.add(new Paragraph("  No saved alerts."));
    else for(var a:motorAlerts)doc.add(new Paragraph("  "+a.getCreatedAt()+" | "+a.getSeverity()+" | "+a.getAlertType()+" | "+a.getStatus()+" — "+safe(a.getMessage())));
   }
   doc.add(new Paragraph("\nRecent CSV / diagnostic analysis history:"));
   for(var a:analyses.findTop100ByOwner_IdOrderByCreatedAtDesc(ownerId).stream().limit(25).toList())doc.add(new Paragraph("#"+a.getId()+" | "+a.getCreatedAt()+" | "+safe(a.getSourceFile())+" | "+safe(a.getOverallStatus())+" | healthy="+a.getHealthyCount()+", warning="+a.getWarningCount()+", critical="+a.getCriticalCount()));
   doc.add(new Paragraph("\nInterpretation: anomaly scores and RUL forecasts depend on the selected model, data quality and training set. Validate thresholds and predictions with qualified engineering staff before acting."));doc.close();
   return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\"motorcare-fleet-diagnostics-rul.pdf\"").body(out.toByteArray());
  }catch(Exception e){throw new IllegalStateException("Could not generate fleet diagnostics report",e);}
 }
 private static String safe(String s){return s==null||s.isBlank()?"Not available":s.replaceAll("[\\r\\n]+"," ");}
 private static String n(Double d){return d==null?"n/a":String.format(java.util.Locale.ROOT,"%.2f",d);}
}
