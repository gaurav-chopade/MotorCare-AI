package com.motorcare.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import weka.classifiers.trees.RandomForest;
import weka.core.*;
import weka.core.SerializationHelper;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Supervised RUL regression. It refuses to invent RUL labels: training requires real run-to-failure rul_hours. */
@Service
public class RulJavaMlService {
    private static final List<String> FEATURES=List.of("temperature_c","vibration_mm_s","current_a","voltage_v","speed_rpm","torque_nm");
    private static final Path MODEL=Path.of("data/models/rul-java.model");
    private volatile RandomForest model;
    private volatile Map<String,Object> metadata=Map.of();
    public RulJavaMlService(){try{if(Files.exists(MODEL)){model=(RandomForest)SerializationHelper.read(MODEL.toString());Path meta=MODEL.resolveSibling("rul-java-metadata.json");if(Files.exists(meta)){metadata=new com.fasterxml.jackson.databind.ObjectMapper().readValue(meta.toFile(),Map.class);}}}catch(Exception ignored){model=null;}}

    public synchronized Map<String,Object> train(MultipartFile file)throws Exception{
        List<Map<String,String>> rows=csv(file,true);if(rows.size()<30)throw new IllegalArgumentException("Provide at least 30 labelled readings from at least 3 distinct assets");
        Set<String> assets=new TreeSet<>();for(Map<String,String> r:rows){String asset=r.getOrDefault("asset_id","").trim();if(asset.isBlank())throw new IllegalArgumentException("asset_id cannot be blank");assets.add(asset);}if(assets.size()<3)throw new IllegalArgumentException("RUL training requires at least 3 distinct asset_id values");
        ArrayList<Attribute> attrs=new ArrayList<>();for(String f:FEATURES)attrs.add(new Attribute(f));attrs.add(new Attribute("rul_hours"));Instances data=new Instances("motorcare-rul",attrs,rows.size());data.setClassIndex(FEATURES.size());
        for(int i=0;i<rows.size();i++){Map<String,String> r=rows.get(i);double[] v=new double[FEATURES.size()+1];for(int j=0;j<FEATURES.size();j++)v[j]=number(r.get(FEATURES.get(j)),"row "+(i+2)+", "+FEATURES.get(j));v[FEATURES.size()]=number(r.get("rul_hours"),"row "+(i+2)+", rul_hours");if(v[FEATURES.size()]<0)throw new IllegalArgumentException("rul_hours cannot be negative");data.add(new DenseInstance(1,v));}
        List<String> assetList=new ArrayList<>(assets);Collections.shuffle(assetList,new Random(42));int testN=Math.max(1,(int)Math.ceil(assetList.size()*.25));Set<String> testAssets=new HashSet<>(assetList.subList(0,testN));Instances train=new Instances(data,0),test=new Instances(data,0);for(int i=0;i<rows.size();i++)(testAssets.contains(rows.get(i).get("asset_id"))?test:train).add(data.instance(i));if(train.numInstances()==0||test.numInstances()==0)throw new IllegalArgumentException("Unable to create asset-level holdout; add more assets");
        RandomForest rf=new RandomForest();rf.setNumIterations(300);rf.setSeed(42);rf.buildClassifier(train);double mae=0,sse=0,mean=0;List<Double> residuals=new ArrayList<>();for(Instance in:test)mean+=in.classValue();mean/=test.numInstances();double sst=0;for(Instance in:test){double e=rf.classifyInstance(in)-in.classValue();mae+=Math.abs(e);residuals.add(Math.abs(e));sse+=e*e;double d=in.classValue()-mean;sst+=d*d;}mae/=test.numInstances();double rmse=Math.sqrt(sse/test.numInstances()),r2=sst==0?0:1-sse/sst;Collections.sort(residuals);double residualQ90=residuals.get(Math.min(residuals.size()-1,(int)Math.ceil(residuals.size()*.90)-1));
        Files.createDirectories(MODEL.getParent());SerializationHelper.write(MODEL.toString(),rf);model=rf;metadata=Map.ofEntries(
            Map.entry("model", "Weka RandomForest regression"),
            Map.entry("features", FEATURES),
            Map.entry("target", "rul_hours"),
            Map.entry("unit", "hours"),
            Map.entry("rows", rows.size()),
            Map.entry("assetCount", assets.size()),
            Map.entry("trainAssets", assetList.subList(testN,assetList.size())),
            Map.entry("testAssets", assetList.subList(0,testN)),
            Map.entry("metrics", Map.of("maeHours",mae,"rmseHours",rmse,"r2",r2)),
            Map.entry("absoluteResidual90thPercentileHours", residualQ90),
            Map.entry("validation", "Group holdout by asset_id; research baseline only")
        );new com.fasterxml.jackson.databind.ObjectMapper().writeValue(MODEL.resolveSibling("rul-java-metadata.json").toFile(),metadata);
        return Map.of("status","trained","metadata",metadata,"note","Use independent run-to-failure assets for validation. CWRU fault classes do not provide RUL labels.");
    }
    public Map<String,Object> predict(MultipartFile file)throws Exception{if(model==null)throw new IllegalStateException("RUL model is not trained. Train using labelled run-to-failure CSV with rul_hours first.");List<Map<String,String>> rows=csv(file,false);if(rows.isEmpty()||rows.size()>10000)throw new IllegalArgumentException("CSV must contain between 1 and 10,000 rows");ArrayList<Attribute> attrs=new ArrayList<>();for(String f:FEATURES)attrs.add(new Attribute(f));attrs.add(new Attribute("rul_hours"));Instances header=new Instances("rul-inference",attrs,0);header.setClassIndex(FEATURES.size());java.time.Instant predictedAt=java.time.Instant.now();List<Map<String,Object>> results=new ArrayList<>();double q90=metadata.get("absoluteResidual90thPercentileHours") instanceof Number n?n.doubleValue():0;for(int i=0;i<rows.size();i++){double[] v=new double[FEATURES.size()+1];for(int j=0;j<FEATURES.size();j++)v[j]=number(rows.get(i).get(FEATURES.get(j)),"row "+(i+2));v[FEATURES.size()]=Double.NaN;Instance in=new DenseInstance(1,v);in.setDataset(header);double estimate=Math.max(0,model.classifyInstance(in));Map<String,Object> p=new LinkedHashMap<>();p.put("rowNumber",i+1);p.put("assetId",rows.get(i).getOrDefault("asset_id","UNSPECIFIED"));p.put("estimatedRulHours",Math.round(estimate*100.0)/100.0);p.put("unit","hours");p.put("status","PREDICTED");p.put("predictedAt",predictedAt.toString());p.put("researchRangeLowHours",Math.round(Math.max(0,estimate-q90)*100.0)/100.0);p.put("researchRangeHighHours",Math.round((estimate+q90)*100.0)/100.0);results.add(p);}Map<String,Object> metrics=metadata.get("metrics") instanceof Map<?,?> m?(Map<String,Object>)m:Map.of();return Map.of("filename",file.getOriginalFilename(),"results",results,"totalRows",results.size(),"status","PREDICTED","unit","hours","predictedAt",predictedAt.toString(),"modelMetrics",metrics,"uncertaintyMethod","90th percentile absolute residual from asset-level holdout","warning","Research estimate only; not a certified maintenance interval.");}
    public Map<String,Object> health(){return Map.of("trained",model!=null,"model","Java Weka RandomForest regression","metadata",metadata,"requiredTrainingColumns",List.of("asset_id","timestamp","rul_hours",FEATURES.get(0),FEATURES.get(1),FEATURES.get(2),FEATURES.get(3),FEATURES.get(4),FEATURES.get(5)),"note","No RUL is inferred from fault-class labels or synthetic demo data.");}
    private List<Map<String,String>> csv(MultipartFile file,boolean training)throws Exception{if(file==null||file.isEmpty()||!file.getOriginalFilename().toLowerCase(Locale.ROOT).endsWith(".csv"))throw new IllegalArgumentException("Upload a CSV file");try(BufferedReader br=new BufferedReader(new InputStreamReader(file.getInputStream()))){String h=br.readLine();if(h==null)return List.of();List<String> headers=split(h.replace("\uFEFF",""));List<String> required=new ArrayList<>(FEATURES);if(training){required.add("asset_id");required.add("rul_hours");}if(training)required.add("timestamp");for(String f:required)if(!headers.contains(f))throw new IllegalArgumentException("Missing required column: "+f);List<Map<String,String>> out=new ArrayList<>();String line;while((line=br.readLine())!=null){if(line.isBlank())continue;List<String> cells=split(line);if(cells.size()!=headers.size())throw new IllegalArgumentException("Invalid CSV row");Map<String,String> r=new HashMap<>();for(int i=0;i<headers.size();i++)r.put(headers.get(i),cells.get(i));out.add(r);}return out;}}
    private List<String> split(String s){return Arrays.stream(s.split(",",-1)).map(String::trim).toList();}
    private double number(String s,String field){try{double v=Double.parseDouble(s);if(!Double.isFinite(v))throw new NumberFormatException();return v;}catch(Exception e){throw new IllegalArgumentException("Invalid numeric value for "+field);}}
}
