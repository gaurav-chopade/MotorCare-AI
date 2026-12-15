package com.motorcare.service;

import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.multipart.MultipartFile;
import weka.classifiers.trees.RandomForest;
import weka.classifiers.Evaluation;
import weka.core.Attribute;
import weka.core.DenseInstance;
import weka.core.Instances;
import weka.core.Instance;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** In-process Java ML implementation for the six-channel operational CSV workflow.
 * The built-in model is synthetic demonstration data, not an industrially validated model.
 */
@Service
public class JavaMlService {
    public static final List<String> FEATURES = List.of("temperature_c", "vibration_mm_s", "current_a", "voltage_v", "speed_rpm", "torque_nm");
    private final List<Attribute> attributes;
    private volatile List<String> classes = List.of("NORMAL", "BEARING_PATTERN", "OVERLOAD_PATTERN");
    private volatile RandomForest classifier;
    private volatile IsolationForestModel anomaly;
    private volatile String trainingSource = "synthetic demonstration baseline";
    private final boolean allowDemoModel;
    private static final java.nio.file.Path MODEL_PATH=java.nio.file.Path.of("data/models/operational-java.model");
    @Value("${motorcare.screen.temperature-c:80}") private double screenTemperatureC = 80;
    @Value("${motorcare.screen.vibration-mm-s:4.5}") private double screenVibrationMmS = 4.5;
    @Value("${motorcare.screen.current-a:8}") private double screenCurrentA = 8;
    @Value("${motorcare.screen.speed-rpm-min:1380}") private double screenSpeedRpmMin = 1380;
    @Value("${motorcare.screen.torque-nm:18}") private double screenTorqueNm = 18;

    @Autowired
    public JavaMlService(@Value("${motorcare.ml.allow-demo-model:false}") boolean allowDemoModel) {
        this.allowDemoModel = allowDemoModel;
        ArrayList<Attribute> attrs = new ArrayList<>();
        for (String f : FEATURES) attrs.add(new Attribute(f));
        attrs.add(new Attribute("label", new ArrayList<>(classes)));
        attributes = List.copyOf(attrs);
        boolean artifactExists = java.nio.file.Files.exists(MODEL_PATH);
        boolean loaded = loadPersistedModel();
        if (loaded && trainingSource.startsWith("synthetic demonstration") && !allowDemoModel) {
            classifier = null; anomaly = null; trainingSource = "unavailable: synthetic model disabled"; loaded = false;
        }
        if (!loaded && artifactExists) {
            classifier = null; anomaly = null;
            if (!trainingSource.startsWith("unavailable:")) trainingSource = "unavailable: saved model could not be loaded";
        } else if (!loaded && allowDemoModel) trainDemoModel();
        else if (!loaded) { classifier = null; anomaly = null; trainingSource = "unavailable"; }
    }

    public synchronized void trainDemoModel() {
        Instances data = new Instances("motorcare-demo", new ArrayList<>(attributes), 900);
        data.setClassIndex(FEATURES.size());
        Random random = new Random(42);
        for (int i = 0; i < 300; i++) {
            addDemo(data, random, new double[]{52,1.8,5.2,415,1460,12.5}, new double[]{7,.55,.7,5,25,1.8}, 0);
            addDemo(data, random, new double[]{62,6.5,5.8,412,1430,13.5}, new double[]{9,1.4,.9,7,35,2}, 1);
            addDemo(data, random, new double[]{82,3,9,405,1370,17}, new double[]{10,1,1.2,9,45,2.5}, 2);
        }
        try {
            RandomForest rf = new RandomForest();
            rf.setNumIterations(250);
            rf.setSeed(42);
            rf.buildClassifier(data);
            double[][] x = new double[data.numInstances()][FEATURES.size()];
            for (int i=0;i<data.numInstances();i++) for(int j=0;j<FEATURES.size();j++) x[i][j]=data.instance(i).value(j);
            IsolationForestModel demoAnomaly = new IsolationForestModel(100, 256, .08, 42);
            demoAnomaly.fit(x);
            classifier = rf;
            anomaly = demoAnomaly;
            trainingSource = "synthetic demonstration baseline";
        } catch (Exception e) { throw new IllegalStateException("Could not initialize Java ML models", e); }
    }

    public synchronized Map<String,Object> train(MultipartFile file) throws Exception {
        List<Map<String,String>> rows=readCsv(file);
        if(rows.size()<20) throw new IllegalArgumentException("Provide at least 20 labelled rows");
        List<String> labels=rows.stream().map(r->r.getOrDefault("label","").trim().toUpperCase(Locale.ROOT)).distinct().sorted().toList();
        if(labels.size()<2 || labels.stream().anyMatch(String::isBlank)) throw new IllegalArgumentException("CSV must contain a label column with at least two classes");for(String label:labels){long count=rows.stream().filter(r->label.equals(r.getOrDefault("label","").trim().toUpperCase(Locale.ROOT))).count();if(count<5)throw new IllegalArgumentException("Each class must contain at least five labelled rows for 5-fold evaluation: "+label);}
        ArrayList<Attribute> attrs=new ArrayList<>(); for(String f:FEATURES)attrs.add(new Attribute(f)); attrs.add(new Attribute("label",new ArrayList<>(labels)));
        Instances data=new Instances("motorcare-labelled",attrs,rows.size()); data.setClassIndex(FEATURES.size());
        for(int ri=0;ri<rows.size();ri++){Map<String,String> row=rows.get(ri);double[] vals=new double[FEATURES.size()+1];for(int j=0;j<FEATURES.size();j++){String v=row.get(FEATURES.get(j));try{vals[j]=Double.parseDouble(v);if(!Double.isFinite(vals[j]))throw new NumberFormatException();}catch(Exception e){throw new IllegalArgumentException("Invalid feature value at CSV row "+(ri+2)+": "+FEATURES.get(j));}}vals[FEATURES.size()]=labels.indexOf(row.get("label").trim().toUpperCase(Locale.ROOT));data.add(new DenseInstance(1,vals));}
        RandomForest cvModel=new RandomForest();cvModel.setNumIterations(300);cvModel.setSeed(42);Evaluation evaluation=new Evaluation(data);evaluation.crossValidateModel(cvModel,data,5,new Random(42));RandomForest rf=new RandomForest();rf.setNumIterations(300);rf.setSeed(42);rf.buildClassifier(data);List<String> trainedClasses=List.copyOf(labels);Map<String,Object> report=new LinkedHashMap<>();double[][] confusion=evaluation.confusionMatrix();for(int i=0;i<labels.size();i++)report.put(labels.get(i),Map.of("precision",evaluation.precision(i),"recall",evaluation.recall(i),"f1Score",evaluation.fMeasure(i),"support",(int)Arrays.stream(confusion[i]).sum()));
        double[][] x=new double[data.numInstances()][FEATURES.size()];for(int i=0;i<x.length;i++)for(int j=0;j<FEATURES.size();j++)x[i][j]=data.instance(i).value(j);
        IsolationForestModel iso=new IsolationForestModel(100,256,.08,42);iso.fit(x);String source="user-labelled operational CSV dataset";persistModels(rf,iso,trainedClasses,source);classifier=rf;classes=trainedClasses;anomaly=iso;trainingSource=source;
        return Map.of("status","trained","rows",rows.size(),"classes",labels,"classifier","Java Weka Random Forest","anomalyDetector","Java Isolation Forest","accuracy",evaluation.pctCorrect()/100.0,"report",report,"confusionMatrix",confusion,"note","Five-fold cross-validation is an internal estimate, not a substitute for independent asset-level validation.");
    }

    private boolean loadPersistedModel(){try{if(!java.nio.file.Files.exists(MODEL_PATH))return false;try(java.io.ObjectInputStream in=new java.io.ObjectInputStream(java.nio.file.Files.newInputStream(MODEL_PATH))){Object[] saved=(Object[])in.readObject();classifier=(RandomForest)saved[0];anomaly=(IsolationForestModel)saved[1];classes=(List<String>)saved[2];trainingSource=(String)saved[3];return classifier!=null&&anomaly!=null;}}catch(Exception ex){return false;}}
    public Map<String,Object> modelStatus(){String status=classifier==null||anomaly==null?"UNAVAILABLE":trainingSource.startsWith("synthetic demonstration")?"SYNTHETIC_DEMO":"TRAINED";return Map.of("status",status,"trainingData",trainingSource,"classifier","Java Weka Random Forest","anomalyDetector","Java Isolation Forest","demoModeEnabled",allowDemoModel);}
    private void persistModels(RandomForest candidateClassifier,IsolationForestModel candidateAnomaly,List<String> candidateClasses,String source){java.nio.file.Path temporary=null;try{java.nio.file.Files.createDirectories(MODEL_PATH.getParent());temporary=java.nio.file.Files.createTempFile(MODEL_PATH.getParent(),"operational-java-",".tmp");try(java.io.ObjectOutputStream out=new java.io.ObjectOutputStream(java.nio.file.Files.newOutputStream(temporary))){out.writeObject(new Object[]{candidateClassifier,candidateAnomaly,candidateClasses,source});out.flush();}try{java.nio.file.Files.move(temporary,MODEL_PATH,java.nio.file.StandardCopyOption.ATOMIC_MOVE,java.nio.file.StandardCopyOption.REPLACE_EXISTING);}catch(java.nio.file.AtomicMoveNotSupportedException ex){java.nio.file.Files.move(temporary,MODEL_PATH,java.nio.file.StandardCopyOption.REPLACE_EXISTING);}}catch(Exception ex){throw new IllegalStateException("Could not persist Java ML models",ex);}finally{if(temporary!=null)try{java.nio.file.Files.deleteIfExists(temporary);}catch(java.io.IOException ignored){}}}

    private void addDemo(Instances data, Random r, double[] means, double[] sd, int label) {
        double[] values = new double[FEATURES.size()+1];
        for(int j=0;j<FEATURES.size();j++) values[j]=means[j]+r.nextGaussian()*sd[j];
        values[FEATURES.size()] = label;
        data.add(new DenseInstance(1.0, values));
    }

    public Map<String,Object> analyze(MultipartFile file) throws Exception {
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("Please select a CSV file");
        if (file.getOriginalFilename()==null || !file.getOriginalFilename().toLowerCase(Locale.ROOT).endsWith(".csv")) throw new IllegalArgumentException("Upload a .csv file");
        List<Map<String,String>> rows = readCsv(file);
        if(rows.isEmpty()) throw new IllegalArgumentException("CSV has no data rows");
        if(rows.size()>10000) throw new IllegalArgumentException("Maximum 10,000 rows per upload");
        if(classifier==null||anomaly==null) throw new IllegalStateException("No trained operational Java ML model is available");
        int[] counts = new int[3];
        List<Map<String,Object>> results = new ArrayList<>();
        ArrayList<Attribute> predictionAttributes=new ArrayList<>(); for(String f:FEATURES)predictionAttributes.add(new Attribute(f)); predictionAttributes.add(new Attribute("label",new ArrayList<>(classes))); Instances header = new Instances("motorcare-input", predictionAttributes, 0); header.setClassIndex(FEATURES.size());
        for(int idx=0;idx<rows.size();idx++) {
            Map<String,String> row=rows.get(idx); double[] x=new double[FEATURES.size()]; boolean any=false;
            for(int j=0;j<FEATURES.size();j++) { String raw=row.get(FEATURES.get(j)); if(raw!=null&&!raw.isBlank()) { x[j]=Double.parseDouble(raw.trim()); if(!Double.isFinite(x[j])) throw new IllegalArgumentException("Sensor values must be finite (row "+(idx+2)+")"); any=true; } else x[j]=Double.NaN; }
            if(!any) throw new IllegalArgumentException("Each row must contain at least one numeric sensor reading (row "+(idx+2)+")");
            List<String> missing= new ArrayList<>();
            for(int j=0;j<x.length;j++) if(Double.isNaN(x[j])) missing.add(FEATURES.get(j));
            if(!missing.isEmpty()) throw new IllegalArgumentException(
                    "Missing sensor values at CSV row "+(idx+2)+": "+String.join(", ",missing));
            Instance inst=new DenseInstance(1.0, Arrays.copyOf(x,x.length+1)); inst.setDataset(header);
            double[] probs=classifier.distributionForInstance(inst); int best=0; for(int j=1;j<probs.length;j++)if(probs[j]>probs[best])best=j;
            String label=classes.get(best); double anomalyScore=anomaly.score(x); boolean outlier=anomalyScore>anomaly.threshold;
            String status="NORMAL".equals(label)&&!outlier?"HEALTHY":("OVERLOAD_PATTERN".equals(label)?"CRITICAL":"WARNING");
            int statusIndex="HEALTHY".equals(status)?0:("WARNING".equals(status)?1:2); counts[statusIndex]++;
            List<Map<String,Object>> flags=screen(x);
            Map<String,Object> readings=new LinkedHashMap<>(); for(int j=0;j<FEATURES.size();j++) readings.put(FEATURES.get(j),x[j]);
            Map<String,Object> result=new LinkedHashMap<>(); result.put("rowNumber",idx+1); result.put("motorId",row.getOrDefault("motor_id","UNSPECIFIED")); result.put("predictedPattern",label); result.put("status",status); result.put("modelConfidence",Math.round(probs[best]*10000.0)/100.0); result.put("anomalyDetected",outlier); result.put("anomalyScore",Math.round(anomalyScore*10000.0)/10000.0); result.put("screeningFlags",flags); result.put("readings",readings); results.add(result);
        }
        Map<String,Object> summary=Map.of("HEALTHY",counts[0],"WARNING",counts[1],"CRITICAL",counts[2]);
        Map<String,Object> modelInfo=new LinkedHashMap<>(); modelInfo.put("classifier","Java Weka Random Forest"); modelInfo.put("anomalyDetector","Java Isolation Forest"); modelInfo.put("trainingData",trainingSource); modelInfo.put("mode",trainingSource.startsWith("synthetic demonstration")?"SYNTHETIC_DEMO":"TRAINED"); modelInfo.put("warning","Research/educational output only. Validate using representative labelled motor data before operational use."); modelInfo.put("screeningLimits",Map.of("temperature_c",screenTemperatureC,"vibration_mm_s",screenVibrationMmS,"current_a",screenCurrentA,"speed_rpm_min",screenSpeedRpmMin,"torque_nm",screenTorqueNm)); modelInfo.put("explanationNote","Screening flags are configurable review prompts, not fault diagnoses or universal standards.");
        Map<String,Object> response=new LinkedHashMap<>(); response.put("filename",file.getOriginalFilename()); response.put("totalRows",results.size()); response.put("summary",summary); response.put("results",results); response.put("modelInfo",modelInfo); return response;
    }

    private List<Map<String,String>> readCsv(MultipartFile file) throws Exception {
        try(BufferedReader br=new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String headerLine=br.readLine(); if(headerLine==null) return List.of(); List<String> headers=parseLine(headerLine); for(int i=0;i<headers.size();i++)headers.set(i,headers.get(i).replace("\uFEFF","").trim());
            List<String> missing=FEATURES.stream().filter(f->!headers.contains(f)).toList(); if(!missing.isEmpty())throw new IllegalArgumentException("Missing required feature columns: "+missing);
            List<Map<String,String>> rows=new ArrayList<>(); String line; int lineNo=1;
            while((line=br.readLine())!=null){lineNo++; if(line.isBlank())continue; List<String> cells=parseLine(line); if(cells.size()!=headers.size())throw new IllegalArgumentException("Invalid CSV column count at row "+lineNo); Map<String,String> row=new HashMap<>();for(int i=0;i<headers.size();i++)row.put(headers.get(i),cells.get(i)); rows.add(row);}
            return rows;
        }
    }
    private List<String> parseLine(String line){List<String> out=new ArrayList<>();StringBuilder b=new StringBuilder();boolean quoted=false;for(int i=0;i<line.length();i++){char c=line.charAt(i);if(c=='"'){if(quoted&&i+1<line.length()&&line.charAt(i+1)=='"'){b.append('"');i++;}else quoted=!quoted;}else if(c==','&&!quoted){out.add(b.toString());b.setLength(0);}else b.append(c);}out.add(b.toString());return out;}
    private List<Map<String,Object>> screen(double[] x){List<Map<String,Object>> f=new ArrayList<>();String[] names={"temperature_c","vibration_mm_s","current_a","voltage_v","speed_rpm","torque_nm"};double[] limits={screenTemperatureC,screenVibrationMmS,screenCurrentA,0,screenSpeedRpmMin,screenTorqueNm};String[] msgs={"Temperature at or above "+screenTemperatureC+" °C","Vibration at or above "+screenVibrationMmS+" mm/s","Current at or above "+screenCurrentA+" A","","Speed below "+screenSpeedRpmMin+" RPM","Torque at or above "+screenTorqueNm+" Nm"};for(int i:new int[]{0,1,2,4,5})if((i==4&&x[i]<limits[i])||(i!=4&&x[i]>=limits[i]))f.add(Map.of("sensor",names[i],"value",x[i],"message",msgs[i]));return f;}

    /** Small Isolation Forest implementation using random axis-aligned splits. */
    static final class IsolationForestModel implements java.io.Serializable {
        private static final long serialVersionUID=1L;
        private final int trees, sampleSize; private final double contamination; private final Random random; private final List<Node> forest=new ArrayList<>(); private double threshold;
        IsolationForestModel(int trees,int sampleSize,double contamination,long seed){this.trees=trees;this.sampleSize=sampleSize;this.contamination=contamination;this.random=new Random(seed);}
        void fit(double[][] data){forest.clear();List<Double> scores=new ArrayList<>();for(int t=0;t<trees;t++){double[][] sample=sample(data,Math.min(sampleSize,data.length));Node root=build(sample,0,(int)Math.ceil(Math.log(Math.max(2,sample.length))/Math.log(2)));forest.add(root);}for(double[] row:data)scores.add(score(row));scores.sort(Double::compare);threshold=scores.get(Math.max(0,Math.min(scores.size()-1,(int)Math.floor((1-contamination)*scores.size())-1)));}
        boolean isAnomaly(double[] row){return score(row)>threshold;}
        double score(double[] row){double path=0;for(Node n:forest)path+=path(n,row,0);double avg=path/Math.max(1,forest.size());double c= c(sampleSize);return Math.pow(2,-avg/Math.max(.1,c));}
        private Node build(double[][] data,int depth,int max){if(data.length<=1||depth>=max)return new Node(-1,0,null,null,data.length);int dim=random.nextInt(data[0].length);double min=Double.POSITIVE_INFINITY,maxV=Double.NEGATIVE_INFINITY;for(double[] r:data){min=Math.min(min,r[dim]);maxV=Math.max(maxV,r[dim]);}if(min==maxV)return new Node(-1,0,null,null,data.length);double split=min+random.nextDouble()*(maxV-min);List<double[]> left=new ArrayList<>(),right=new ArrayList<>();for(double[] r:data)(r[dim]<split?left:right).add(r);if(left.isEmpty()||right.isEmpty())return new Node(-1,0,null,null,data.length);return new Node(dim,split,build(left.toArray(double[][]::new),depth+1,max),build(right.toArray(double[][]::new),depth+1,max),data.length);}
        private double path(Node n,double[] x,int depth){if(n.dim<0)return depth+c(n.size);return path(x[n.dim]<n.split?n.left:n.right,x,depth+1);}
        private double[][] sample(double[][] data,int size){double[][] s=new double[size][];for(int i=0;i<size;i++)s[i]=data[random.nextInt(data.length)];return s;}
        private double c(int n){if(n<=1)return 0;if(n==2)return 1;double h=Math.log(n-1)+0.5772156649;return 2*h-2.0*(n-1)/n;}
        private record Node(int dim,double split,Node left,Node right,int size) implements java.io.Serializable {}
    }
}
