package com.motorcare.model;
import jakarta.persistence.*; import jakarta.validation.constraints.*; import java.time.*;
@Entity @Table(name="motors") public class Motor {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @NotBlank @Column(nullable=false) private String name;
 @NotBlank @Column(nullable=false) private String motorCode;
 @com.fasterxml.jackson.annotation.JsonIgnore @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="owner_id",nullable=false) private User owner;
 private String location; private String manufacturer; private String model;
 private Double ratedPowerKw; private Double ratedVoltageV; private Integer ratedSpeedRpm;
 private String status="ACTIVE"; private LocalDate installationDate; private LocalDateTime createdAt=LocalDateTime.now();
 public User getOwner(){return owner;} public void setOwner(User v){owner=v;} public Long getId(){return id;} public String getName(){return name;} public void setName(String v){name=v;} public String getMotorCode(){return motorCode;} public void setMotorCode(String v){motorCode=v;} public String getLocation(){return location;} public void setLocation(String v){location=v;} public String getManufacturer(){return manufacturer;} public void setManufacturer(String v){manufacturer=v;} public String getModel(){return model;} public void setModel(String v){model=v;} public Double getRatedPowerKw(){return ratedPowerKw;} public void setRatedPowerKw(Double v){ratedPowerKw=v;} public Double getRatedVoltageV(){return ratedVoltageV;} public void setRatedVoltageV(Double v){ratedVoltageV=v;} public Integer getRatedSpeedRpm(){return ratedSpeedRpm;} public void setRatedSpeedRpm(Integer v){ratedSpeedRpm=v;} public String getStatus(){return status;} public void setStatus(String v){status=v;} public LocalDate getInstallationDate(){return installationDate;} public void setInstallationDate(LocalDate v){installationDate=v;} public LocalDateTime getCreatedAt(){return createdAt;}
}
