package com.motorcare.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motorcare.model.Analysis;
import com.motorcare.repository.AnalysisRepository;
import com.motorcare.repository.MotorRepository;
import com.motorcare.repository.UserRepository;
import com.motorcare.service.JavaMlService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@RestController
@RequestMapping("/api/predictions")
public class PredictionController {
    private static final Logger log = LoggerFactory.getLogger(PredictionController.class);
    private final JavaMlService ml;
    private final MotorRepository motors;
    private final AnalysisRepository analyses;
    private final UserRepository users;
    private final com.motorcare.telemetry.MotorConditionService conditions;
    private final ObjectMapper mapper = new ObjectMapper();

    public PredictionController(JavaMlService ml, MotorRepository motors, AnalysisRepository analyses, UserRepository users, com.motorcare.telemetry.MotorConditionService conditions) {
        this.ml = ml; this.motors = motors; this.analyses = analyses; this.users = users; this.conditions=conditions;
    }

    @PostMapping("/analyze")
    public ResponseEntity<?> analyze(@RequestParam("file") MultipartFile file,
                                      @RequestParam(value = "motorId", required = false) Long motorId,
                                      org.springframework.security.core.Authentication auth) {
        if (file == null || file.isEmpty()) return ResponseEntity.badRequest().body(Map.of("message", "Please select a CSV file"));
        try {
            Map<String,Object> result = ml.analyze(file);
            var owner = users.findByEmailIgnoreCase(auth.getName()).orElseThrow();
            Analysis a = new Analysis(); a.setOwner(owner); a.setSourceFile(file.getOriginalFilename());
            a.setTotalRows(((Number)result.getOrDefault("totalRows",0)).intValue());
            Map<?,?> summary = (Map<?,?>)result.getOrDefault("summary",Map.of());
            a.setHealthyCount(number(summary.get("HEALTHY")));
            a.setWarningCount(number(summary.get("WARNING")));
            a.setCriticalCount(number(summary.get("CRITICAL")));
            a.setOverallStatus(a.getCriticalCount()>0?"CRITICAL":a.getWarningCount()>0?"WARNING":"HEALTHY");
            Map<?,?> info=(Map<?,?>)result.getOrDefault("modelInfo",Map.of());
            a.setModelName(Objects.toString(info.get("classifier"),"Unknown"));
            a.setTrainingData(Objects.toString(info.get("trainingData"),"Unknown"));
            a.setResultsJson(mapper.writeValueAsString(result));
            if(motorId!=null){var motor=motors.findByIdAndOwner_Id(motorId,owner.getId()).orElseThrow(()->new NoSuchElementException("Motor not found"));a.setMotor(motor);
                Object rawRows=result.get("results"); if(rawRows instanceof List<?> list){double maxScore=-1;for(Object item:list)if(item instanceof Map<?,?> row&&row.get("anomalyScore") instanceof Number n)maxScore=Math.max(maxScore,n.doubleValue());if(maxScore>=0)conditions.evaluateModelSignals(motor,owner,maxScore,null);}}
            analyses.save(a); result.put("analysisId",a.getId()); return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) { return ResponseEntity.unprocessableEntity().body(Map.of("message",e.getMessage())); }
        catch (Exception e) { log.error("CSV analysis failed", e); return ResponseEntity.internalServerError().body(Map.of("message","Analysis failed due to a processing error.")); }
    }
    private int number(Object value) { return value instanceof Number n ? n.intValue() : 0; }
}
