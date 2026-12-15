package com.motorcare.service;

import com.jmatio.io.MatFileReader;
import com.jmatio.types.MLArray;
import com.jmatio.types.MLNumericArray;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import weka.classifiers.trees.RandomForest;
import weka.core.Attribute;
import weka.core.DenseInstance;
import weka.core.Instance;
import weka.core.Instances;

import java.io.*;
import java.util.*;

/** Java CWRU vibration pipeline: MATLAB v5 MAT loading, 2048-sample windows, 15 features and Weka RF. */
@Service
public class CwruJavaMlService {
    public static final int WINDOW=2048;
    public static final List<String> FEATURES=List.of("rms","std","peak","peak_to_peak","crest_factor","kurtosis","skewness","shape_factor","impulse_factor","clearance_factor","spectral_centroid_norm","dominant_frequency_norm","spectral_entropy","low_band_energy_ratio","high_band_energy_ratio");
    private volatile RandomForest model;
    private volatile List<String> classes=List.of();
    private volatile Map<String,Object> metadata=Map.of();
    private static final java.nio.file.Path MODEL_PATH=java.nio.file.Path.of("data/models/cwru-java.model");
    public CwruJavaMlService(){try{if(java.nio.file.Files.exists(MODEL_PATH)){try(java.io.ObjectInputStream in=new java.io.ObjectInputStream(java.nio.file.Files.newInputStream(MODEL_PATH))){Object[] saved=(Object[])in.readObject();model=(RandomForest)saved[0];classes=(List<String>)saved[1];metadata=(Map<String,Object>)saved[2];}}}catch(Exception ignored){model=null;classes=List.of();metadata=Map.of();}}

    public Map<String,Object> extract(MultipartFile file) throws Exception {
        Signal signal=load(file); double[] f=features(Arrays.copyOf(signal.samples,Math.min(WINDOW,signal.samples.length)));
        Map<String,Object> values=new LinkedHashMap<>(); for(int i=0;i<FEATURES.size();i++) values.put(FEATURES.get(i),f[i]);
        double[] all=signal.samples;double mean=Arrays.stream(all).average().orElse(0),peak=Arrays.stream(all).map(Math::abs).max().orElse(0),rms=Math.sqrt(Arrays.stream(all).map(v->v*v).average().orElse(0)),std=Math.sqrt(Arrays.stream(all).map(v->(v-mean)*(v-mean)).average().orElse(0));Map<String,Object> legacy=Map.of("mean",mean,"std",std,"rms",rms,"peak",peak,"peakToPeak",Arrays.stream(all).max().orElse(0)-Arrays.stream(all).min().orElse(0),"crestFactor",peak/(rms+1e-12));return Map.of("filename",file.getOriginalFilename(),"signalKey",signal.key,"sampleCount",signal.samples.length,"features",legacy,"windowFeatures",values,"windowSize",WINDOW,"note","Features extracted in Java. Feature extraction alone does not infer a fault label.");
    }

    public synchronized Map<String,Object> train(List<MultipartFile> files,String labelsText) throws Exception {
        List<String> labels=parseLabels(labelsText);
        if(files==null||files.size()<4||labels.size()!=files.size()) throw new IllegalArgumentException("Upload at least 4 MAT files and provide exactly one label per file");
        List<double[]> x=new ArrayList<>(); List<String> y=new ArrayList<>(); List<Integer> group=new ArrayList<>(); List<Map<String,Object>> used=new ArrayList<>();
        for(int i=0;i<files.size();i++) { Signal s=load(files.get(i)); int n=0; for(int off=0;off+WINDOW<=s.samples.length&&n<500;off+=WINDOW){x.add(features(Arrays.copyOfRange(s.samples,off,off+WINDOW)));y.add(labels.get(i));group.add(i);n++;} if(n==0)throw new IllegalArgumentException("No 2,048-sample windows in "+files.get(i).getOriginalFilename()); used.add(Map.of("filename",files.get(i).getOriginalFilename(),"label",labels.get(i),"signalKey",s.key,"windows",n)); }
        Set<String> unique=new TreeSet<>(y); if(unique.size()<2)throw new IllegalArgumentException("At least two fault classes are required");
        List<Integer> trainGroups=new ArrayList<>(),testGroups=new ArrayList<>(); Random rnd=new Random(42);
        for(String c:unique){List<Integer> gs=new ArrayList<>();for(int i=0;i<labels.size();i++)if(labels.get(i).equals(c))gs.add(i);if(gs.size()<2)throw new IllegalArgumentException("Each fault class needs at least two separate MAT files for file-level holdout");Collections.shuffle(gs,rnd);int cut=Math.max(1,(int)Math.round(gs.size()*.25));testGroups.addAll(gs.subList(0,cut));trainGroups.addAll(gs.subList(cut,gs.size()));}
        ArrayList<Attribute> attrs=new ArrayList<>(); for(String f:FEATURES)attrs.add(new Attribute(f));attrs.add(new Attribute("class",new ArrayList<>(unique))); Instances train=new Instances("cwru-train",attrs,x.size());train.setClassIndex(FEATURES.size());Instances test=new Instances("cwru-test",attrs,0);test.setClassIndex(FEATURES.size());
        for(int i=0;i<x.size();i++){double[] v=Arrays.copyOf(x.get(i),FEATURES.size()+1);v[FEATURES.size()]=new ArrayList<>(unique).indexOf(y.get(i));Instance in=new DenseInstance(1,v);if(trainGroups.contains(group.get(i)))train.add(in);else if(testGroups.contains(group.get(i)))test.add(in);}
        RandomForest rf=new RandomForest();rf.setNumIterations(350);rf.setSeed(42);rf.buildClassifier(train);List<String> trainedClasses=List.copyOf(unique);
        int correct=0;int[][] cm=new int[unique.size()][unique.size()];for(Instance in:test){double pred=rf.classifyInstance(in);int a=(int)in.classValue(),b=(int)pred;if(a==b)correct++;cm[a][b]++;}
        double accuracy=test.numInstances()==0?0:(double)correct/test.numInstances();double precision=0,recall=0,f1=0;for(int c=0;c<unique.size();c++){int tp=cm[c][c],fp=0,fn=0;for(int k=0;k<unique.size();k++){if(k!=c){fp+=cm[k][c];fn+=cm[c][k];}}double classPrecision=tp+fp==0?0:(double)tp/(tp+fp),classRecall=tp+fn==0?0:(double)tp/(tp+fn);precision+=classPrecision;recall+=classRecall;f1+=classPrecision+classRecall==0?0:2*classPrecision*classRecall/(classPrecision+classRecall);}precision/=unique.size();recall/=unique.size();f1/=unique.size();Map<String,Object> trainedMetadata=Map.ofEntries(Map.entry("classes",trainedClasses),Map.entry("files",used),Map.entry("windowSize",WINDOW),Map.entry("featureNames",FEATURES),Map.entry("splitMethod","file-level holdout, stratified by class, seed 42"),Map.entry("fileLevelHoldoutAccuracy",accuracy),Map.entry("macroPrecision",precision),Map.entry("macroRecall",recall),Map.entry("macroF1",f1),Map.entry("confusionMatrix",cm),Map.entry("trainingWindows",train.numInstances()),Map.entry("testWindows",test.numInstances()));
        try{java.nio.file.Files.createDirectories(MODEL_PATH.getParent());try(java.io.ObjectOutputStream out=new java.io.ObjectOutputStream(java.nio.file.Files.newOutputStream(MODEL_PATH))){out.writeObject(new Object[]{rf,trainedClasses,trainedMetadata});}}catch(Exception e){throw new IllegalStateException("Could not persist CWRU model",e);}this.model=rf;this.classes=trainedClasses;this.metadata=trainedMetadata;
        return Map.ofEntries(
            Map.entry("status", "trained"),
            Map.entry("model", "Java Weka Random Forest CWRU bearing classifier"),
            Map.entry("files", used),
            Map.entry("windowSize", WINDOW),
            Map.entry("featureNames", FEATURES),
            Map.entry("trainingWindows", train.numInstances()),
            Map.entry("testWindows", test.numInstances()),
            Map.entry("classes", classes),
            Map.entry("fileLevelHoldoutAccuracy", accuracy),
            Map.entry("macroPrecision", precision),
            Map.entry("macroRecall", recall),
            Map.entry("macroF1", f1),
            Map.entry("confusionMatrix", cm),
            Map.entry("evaluationNote", "File-level holdout reduces leakage between windows from the same source file. Research output only.")
        );
    }

    public Map<String,Object> predict(MultipartFile file) throws Exception { if(model==null)throw new IllegalStateException("No CWRU model is trained. Upload labelled MAT files to /api/cwru/train first.");Signal s=load(file);List<double[]> windows=windowFeatures(s.samples);if(windows.isEmpty())throw new IllegalArgumentException("Signal must contain at least 2,048 samples");ArrayList<Attribute> attrs=new ArrayList<>();for(String f:FEATURES)attrs.add(new Attribute(f));attrs.add(new Attribute("class",new ArrayList<>(classes)));Instances header=new Instances("cwru-inference",attrs,0);header.setClassIndex(FEATURES.size());Map<String,Integer> counts=new LinkedHashMap<>();double confidence=0;for(double[] row:windows){double[] v=Arrays.copyOf(row,FEATURES.size()+1);v[FEATURES.size()]=Double.NaN;Instance in=new DenseInstance(1,v);in.setDataset(header);double[] p=model.distributionForInstance(in);int best=0;for(int i=1;i<p.length;i++)if(p[i]>p[best])best=i;counts.merge(classes.get(best),1,Integer::sum);confidence+=p[best];}String winner=counts.entrySet().stream().max(Map.Entry.comparingByValue()).orElseThrow().getKey();return Map.of("filename",file.getOriginalFilename(),"signalKey",s.key,"windows",windows.size(),"windowSize",WINDOW,"predictedClass",winner,"windowClassCounts",counts,"meanConfidencePercent",Math.round(confidence/windows.size()*10000.0)/100.0,"warning","Research result only; confirm with qualified vibration analysis and validated test data."); }
    public Map<String,Object> health(){return Map.of("trained",model!=null,"model","Java Weka Random Forest CWRU bearing classifier","features",FEATURES,"windowSize",WINDOW,"metadata",metadata);}

    private List<String> parseLabels(String raw){if(raw==null)throw new IllegalArgumentException("labels are required");String s=raw.trim();if(s.startsWith("["))s=s.substring(1,s.length()-1).replace("\"","");return Arrays.stream(s.split(",")).map(v->v.trim().toUpperCase(Locale.ROOT)).filter(v->!v.isBlank()).toList();}
    private Signal load(MultipartFile file)throws Exception{
        if(file==null||file.isEmpty()||file.getOriginalFilename()==null||!file.getOriginalFilename().toLowerCase(Locale.ROOT).endsWith(".mat"))
            throw new IllegalArgumentException("Upload a CWRU MATLAB .mat file");
        java.nio.file.Path tempFile=java.nio.file.Files.createTempFile("motorcare-cwru-", ".mat");
        try {
            file.transferTo(tempFile.toFile());
            MatFileReader reader=new MatFileReader(tempFile.toFile());
            Map<String,MLArray> content=reader.getContent();List<Map.Entry<String,MLArray>> candidates=new ArrayList<>(content.entrySet());candidates.removeIf(e->!(e.getValue() instanceof MLNumericArray<?> n)||n.getSize()<WINDOW);candidates.sort((a,b)->Integer.compare(b.getValue().getSize(),a.getValue().getSize()));if(candidates.isEmpty())throw new IllegalArgumentException("No numeric vibration signal with at least 2,048 samples found in MAT file");Map.Entry<String,MLArray> best=candidates.stream().filter(e->e.getKey().endsWith("_DE_time")).findFirst().orElse(candidates.get(0));MLNumericArray<?> arr=(MLNumericArray<?>)best.getValue();double[] signal=new double[arr.getSize()];int k=0;for(int i=0;i<arr.getM();i++)for(int j=0;j<arr.getN();j++){Number n=arr.getReal(i,j);signal[k++]=n.doubleValue();}return new Signal(best.getKey(),Arrays.stream(signal).filter(Double::isFinite).toArray());
        } finally { java.nio.file.Files.deleteIfExists(tempFile); }
    }
    private List<double[]> windowFeatures(double[] signal){List<double[]> out=new ArrayList<>();for(int i=0;i+WINDOW<=signal.length&&out.size()<500;i+=WINDOW)out.add(features(Arrays.copyOfRange(signal,i,i+WINDOW)));return out;}
    private double[] features(double[] raw){int n=raw.length;double mean=Arrays.stream(raw).average().orElse(0);double[] x=raw.clone();for(int i=0;i<n;i++)x[i]-=mean;double rms=0,abs=0,peak=0,root=0,m2=0,m3=0,m4=0;for(double v:x){rms+=v*v;abs+=Math.abs(v);peak=Math.max(peak,Math.abs(v));root+=Math.sqrt(Math.abs(v));}rms=Math.sqrt(rms/n);abs/=n;root=Math.pow(root/n,2);double std=rms;for(double v:x){double z=v/(std+1e-12);m2+=z*z;m3+=z*z*z;m4+=z*z*z*z;}double kurt=m4/n,skew=m3/n;double[] mag=fftMagnitude(x);double total=0,power=0,cent=0,max=0;int dominant=0;for(int k=1;k<mag.length;k++){total+=mag[k];power+=mag[k]*mag[k];if(mag[k]>max){max=mag[k];dominant=k;}cent+=k*mag[k];}double entropy=0,low=0,high=0;for(int k=1;k<mag.length;k++){double p=mag[k]*mag[k]/(power+1e-12);if(p>0)entropy-=p*Math.log(p);if((double)k/n<=.1)low+=p;else high+=p;}entropy/=Math.log(Math.max(2,mag.length-1));return new double[]{rms,std,peak,Arrays.stream(x).max().orElse(0)-Arrays.stream(x).min().orElse(0),peak/(rms+1e-12),kurt,skew,rms/(abs+1e-12),peak/(abs+1e-12),peak/(root+1e-12),cent/(total+1e-12)/n,(double)dominant/n,entropy,low,high};}
    private double[] fftMagnitude(double[] input){int n=input.length;double[] re=input.clone(),im=new double[n];for(int i=1,j=0;i<n;i++){int bit=n>>1;for(; (j&bit)!=0;bit>>=1)j^=bit;j^=bit;if(i<j){double t=re[i];re[i]=re[j];re[j]=t;}}for(int len=2;len<=n;len<<=1){double angle=-2*Math.PI/len;double wr0=Math.cos(angle),wi0=Math.sin(angle);for(int i=0;i<n;i+=len){double wr=1,wi=0;for(int j=0;j<len/2;j++){int u=i+j,v=i+j+len/2;double vr=re[v]*wr-im[v]*wi,vi=re[v]*wi+im[v]*wr;re[v]=re[u]-vr;im[v]=im[u]-vi;re[u]+=vr;im[u]+=vi;double next=wr*wr0-wi*wi0;wi=wr*wi0+wi*wr0;wr=next;}}}double[] mag=new double[n/2];for(int i=0;i<mag.length;i++)mag[i]=Math.hypot(re[i],im[i]);return mag;}
    private record Signal(String key,double[] samples){}
}
