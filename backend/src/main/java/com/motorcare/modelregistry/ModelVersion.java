package com.motorcare.modelregistry;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="ml_model_versions", indexes=@Index(name="idx_model_type_version", columnList="model_type, version_number"))
public class ModelVersion {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="model_type", nullable=false, length=40) private String modelType;
    @Column(name="version_number", nullable=false) private Integer versionNumber;
    @Column(name="source_file", length=255) private String sourceFile;
    @Column(name="metrics_json", columnDefinition="TEXT") private String metricsJson;
    @Column(name="trained_at", nullable=false) private LocalDateTime trainedAt=LocalDateTime.now();
    @Column(name="trained_by", length=190) private String trainedBy;
    protected ModelVersion() {}
    public ModelVersion(String type,int version,String source,String metrics,String user){this.modelType=type;this.versionNumber=version;this.sourceFile=source;this.metricsJson=metrics;this.trainedBy=user;}
    public Long getId(){return id;} public String getModelType(){return modelType;} public Integer getVersionNumber(){return versionNumber;} public String getSourceFile(){return sourceFile;} public String getMetricsJson(){return metricsJson;} public LocalDateTime getTrainedAt(){return trainedAt;} public String getTrainedBy(){return trainedBy;}
}
