package com.motorcare.repository;
import com.motorcare.model.Motor; import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface MotorRepository extends JpaRepository<Motor,Long> { List<Motor> findAllByOwner_IdOrderByCreatedAtDesc(Long ownerId); Optional<Motor> findByIdAndOwner_Id(Long id,Long ownerId); Optional<Motor> findByMotorCodeIgnoreCaseAndOwner_Id(String code,Long ownerId); long countByOwner_Id(Long ownerId); }
