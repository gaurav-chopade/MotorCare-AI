package com.motorcare.modelregistry;

import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController @RequestMapping("/api/ml/models")
public class ModelRegistryController {
 private final ModelVersionRepository versions;
 public ModelRegistryController(ModelVersionRepository versions){this.versions=versions;}
 public record VersionRequest(String modelType,String sourceFile,Map<String,Object> metrics){}
 @GetMapping public List<ModelVersion> list(){return versions.findTop50ByOrderByTrainedAtDesc();}
 @PostMapping("/versions") @PreAuthorize("hasRole('ADMIN')") public ResponseEntity<ModelVersion> record(@RequestBody VersionRequest body, Authentication auth){
  if(body.modelType()==null||!Set.of("OPERATIONAL","CWRU","RUL").contains(body.modelType().toUpperCase())) throw new IllegalArgumentException("modelType must be OPERATIONAL, CWRU or RUL");
  String type=body.modelType().toUpperCase(); int version=(int)versions.countByModelType(type)+1;
  String json; try{json=new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(body.metrics()==null?Map.of():body.metrics());}catch(Exception e){throw new IllegalArgumentException("Invalid metrics");}
  return ResponseEntity.status(201).body(versions.save(new ModelVersion(type,version,body.sourceFile(),json,auth.getName())));
 }
}
