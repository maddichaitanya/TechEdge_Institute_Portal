package com.techedge.portal.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name="batches")
@Setter
@Getter
public class Batch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name="course_id",nullable = false)
    private Course course;

    @Column(name="batch_code",nullable = false,unique = true,length = 30)
    private String batchCode;

    @Column(name="start_date",nullable = false)
    private LocalDate startDate;

    @Column(name="end_date", nullable = false)
    private LocalDate endDate;

    @Column(length=50)
    private String timing;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BatchMode mode;

    @Column(name = "trainer_name", length=100)
    private String trainerName;

    @Column(name = "total_seats", nullable = false)
    private Integer totalSeats;

    @Column(name="available_seats", nullable = false)
    private Integer availableSeats;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BatchStatus status;


    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Course getCourse() {
        return course;
    }

    public String getBatchCode() {
        return batchCode;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public String getTiming() {
        return timing;
    }


    public BatchMode getMode() {
        return mode;
    }


    public String getTrainerName() {
        return trainerName;
    }

    public Integer getTotalSeats() {
        return totalSeats;
    }

    public Integer getAvailableSeats() {
        return availableSeats;
    }

    public BatchStatus getStatus() {
        return status;
    }

    public void setCourse(Course v) { this.course = v; }
    public void setBatchCode(String v) { this.batchCode = v; }
    public void setStartDate(LocalDate v) { this.startDate = v; }
    public void setEndDate(LocalDate v) { this.endDate = v; }
    public void setTiming(String v) { this.timing = v; }
    public void setMode(BatchMode v) { this.mode = v; }
    public void setTrainerName(String v) { this.trainerName = v; }
    public void setTotalSeats(Integer v) { this.totalSeats = v; }
    public void setAvailableSeats(Integer v) { this.availableSeats = v; }
    public void setStatus(BatchStatus v) { this.status = v; }

}
