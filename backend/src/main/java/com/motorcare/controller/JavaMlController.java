package com.motorcare.controller;

import com.motorcare.service.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.*;

@RestController
@RequestMapping("/api/ml")
public class JavaMlController {
 private final JavaMlService operational; private final CwruJavaMlService cwru; private final RulJavaMlService rul; private final com.motorcare.modelregistry.ModelVersionRepository versions;
 public JavaMlController(JavaMlService operational,CwruJavaMlService cwru,RulJavaMlService rul,com.motorcare.modelregistry.ModelVersionRepository versions){this.operational=operational;this.cwru=cwru;this.rul=rul;this.versions=versions;}
 @GetMapping public Map<String,Object> root(){return Map.of("application","MotorCare AI Java ML","status","UP");}
 @GetMapping("/metrics") public Map<String,Object> metrics(){return Map.of("status","UP","runtime","Spring Boot / Java 21","note","Metrics endpoint retained; detailed request counters are not yet implemented in this Java migration.");}
 @GetMapping("/health") public Map<String,Object> health(){return Map.of("status","UP","features",JavaMlService.FEATURES,"classifier","Java Weka Random Forest","anomalyDetector","Java Isolation Forest","modelSource","in-process Java model");}
 @PostMapping("/predict-csv") public ResponseEntity<?> predict(@RequestParam("file") MultipartFile f){try{return ResponseEntity.ok(operational.analyze(f));}catch(Exception e){return ResponseEntity.unprocessableEntity().body(Map.of("message",Objects.toString(e.getMessage(),"CSV prediction failed")));}}
 @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')") @PostMapping("/train") public ResponseEntity<?> train(@RequestParam("file") MultipartFile f,org.springframework.security.core.Authentication auth){try{Object result=operational.train(f);recordVersion("OPERATIONAL",f.getOriginalFilename(),result,auth.getName());return ResponseEntity.ok(result);}catch(Exception e){return ResponseEntity.unprocessableEntity().body(Map.of("message",Objects.toString(e.getMessage(),"Training failed")));}}
 @PostMapping("/cwru/features") public ResponseEntity<?> features(@RequestParam("file") MultipartFile f){try{return ResponseEntity.ok(cwru.extract(f));}catch(Exception e){return ResponseEntity.unprocessableEntity().body(Map.of("message",Objects.toString(e.getMessage(),"CWRU feature extraction failed")));}}
 @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')") @PostMapping("/cwru/train") public ResponseEntity<?> trainCwru(@RequestParam("files") List<MultipartFile> files,@RequestParam("labels") String labels,org.springframework.security.core.Authentication auth){try{Object result=cwru.train(files,labels);recordVersion("CWRU",files.stream().map(MultipartFile::getOriginalFilename).filter(Objects::nonNull).reduce((a,b)->a+";"+b).orElse("CWRU MAT files"),result,auth.getName());return ResponseEntity.ok(result);}catch(Exception e){return ResponseEntity.unprocessableEntity().body(Map.of("message",Objects.toString(e.getMessage(),"CWRU training failed")));}}
 @PostMapping("/cwru/predict") public ResponseEntity<?> predictCwru(@RequestParam("file") MultipartFile f){try{return ResponseEntity.ok(cwru.predict(f));}catch(Exception e){return ResponseEntity.unprocessableEntity().body(Map.of("message",Objects.toString(e.getMessage(),"CWRU prediction failed")));}}
 @GetMapping("/cwru/health") public Map<String,Object> cwruHealth(){return cwru.health();}
 @GetMapping("/rul/health") public Map<String,Object> rulHealth(){return rul.health();}
 @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')") @PostMapping("/rul/train") public ResponseEntity<?> trainRul(@RequestParam("file") MultipartFile f,org.springframework.security.core.Authentication auth){try{Object result=rul.train(f);recordVersion("RUL",f.getOriginalFilename(),result,auth.getName());return ResponseEntity.ok(result);}catch(Exception e){return ResponseEntity.unprocessableEntity().body(Map.of("message",Objects.toString(e.getMessage(),"RUL training failed")));}}
 @PostMapping("/rul/predict") public ResponseEntity<?> predictRul(@RequestParam("file") MultipartFile f){try{return ResponseEntity.ok(rul.predict(f));}catch(Exception e){return ResponseEntity.unprocessableEntity().body(Map.of("message",Objects.toString(e.getMessage(),"RUL prediction failed")));}}
 @GetMapping("/model-info") public Map<String,Object> modelInfo(){return Map.of("operationalModel",Map.of("classifier","Java Weka Random Forest","anomalyDetector","Java Isolation Forest","features",JavaMlService.FEATURES),"cwruModel",cwru.health(),"rulModel",rul.health(),"disclaimer","Research output only; confidence is not a calibrated probability of failure.");}
 private void recordVersion(String type,String source,Object metrics,String user){try{String json=new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(metrics);int version=(int)versions.countByModelType(type)+1;versions.save(new com.motorcare.modelregistry.ModelVersion(type,version,source,json,user));}catch(Exception ignored){/* Training result remains successful even if audit metadata cannot be serialized. */}}
}
