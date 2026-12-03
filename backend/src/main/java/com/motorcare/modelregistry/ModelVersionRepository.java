package com.motorcare.modelregistry;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface ModelVersionRepository extends JpaRepository<ModelVersion,Long> {
 List<ModelVersion> findTop50ByOrderByTrainedAtDesc();
 long countByModelType(String modelType);
}
