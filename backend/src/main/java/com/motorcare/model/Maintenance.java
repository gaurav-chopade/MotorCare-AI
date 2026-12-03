package com.motorcare.model;
import jakarta.persistence.*; import jakarta.validation.constraints.*; import java.time.*;
@Entity @Table(name="maintenance_tasks") public class Maintenance {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @com.fasterxml.jackson.annotation.JsonIgnore @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="owner_id",nullable=false) private User owner;
 @ManyToOne(fetch=FetchType.EAGER) @JoinColumn(name="motor_id",nullable=false) private Motor motor;
 @NotBlank private String title; @Column(columnDefinition="TEXT") private String description;
 private String priority="MEDIUM"; private String status="OPEN"; private LocalDate dueDate; private LocalDateTime createdAt=LocalDateTime.now(); private LocalDateTime completedAt;
 public User getOwner(){return owner;} public void setOwner(User v){owner=v;} public Long getId(){return id;} public Motor getMotor(){return motor;} public void setMotor(Motor v){motor=v;} public String getTitle(){return title;} public void setTitle(String v){title=v;} public String getDescription(){return description;} public void setDescription(String v){description=v;} public String getPriority(){return priority;} public void setPriority(String v){priority=v;} public String getStatus(){return status;} public void setStatus(String v){status=v;} public LocalDate getDueDate(){return dueDate;} public void setDueDate(LocalDate v){dueDate=v;} public LocalDateTime getCreatedAt(){return createdAt;} public LocalDateTime getCompletedAt(){return completedAt;} public void setCompletedAt(LocalDateTime v){completedAt=v;}
}
