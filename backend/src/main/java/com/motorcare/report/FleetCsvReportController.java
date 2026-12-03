package com.motorcare.report;

import com.motorcare.repository.UserRepository;
import com.motorcare.telemetry.MotorConditionService;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.nio.charset.StandardCharsets;

@RestController @RequestMapping("/api/reports")
public class FleetCsvReportController {
 private final MotorConditionService conditions; private final UserRepository users;
 public FleetCsvReportController(MotorConditionService conditions,UserRepository users){this.conditions=conditions;this.users=users;}
 @GetMapping(value="/fleet.csv",produces="text/csv")
 public ResponseEntity<byte[]> fleet(Authentication auth){
  var owner=users.findByEmailIgnoreCase(auth.getName()).orElseThrow(); var summary=conditions.summary(owner);
  StringBuilder csv=new StringBuilder("motor_id,motor_code,motor_name,health_score,condition,temperature_c,vibration_mm_s,current_a,recorded_at,reasons\n");
  for(var m:summary.motors()){csv.append(m.motorId()).append(',').append(q(m.motorCode())).append(',').append(q(m.motorName())).append(',').append(val(m.healthScore())).append(',').append(q(m.condition())).append(',').append(val(m.temperatureC())).append(',').append(val(m.vibrationMmS())).append(',').append(val(m.currentA())).append(',').append(q(String.valueOf(m.recordedAt()))).append(',').append(q(String.join("; ",m.reasons()))).append('\n');}
  return ResponseEntity.ok().contentType(MediaType.parseMediaType("text/csv")).header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename= motorcare-fleet-health.csv").body(csv.toString().getBytes(StandardCharsets.UTF_8));
 }
 private String q(String s){return "\""+String.valueOf(s==null?"":s).replace("\"","\"\"")+"\"";} private String val(Object v){return v==null?"":v.toString();}
}
