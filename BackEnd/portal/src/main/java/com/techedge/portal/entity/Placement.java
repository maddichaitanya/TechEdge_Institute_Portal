package com.techedge.portal.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "placements")
public class Placement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    @ManyToOne(fetch = FetchType.LAZY)              // course is optional
    @JoinColumn(name = "course_id")
    private Course course;

    @Column(name = "job_title", nullable = false, length = 120)
    private String jobTitle;

    @Column(name = "package_lpa", precision = 5, scale = 2)
    private BigDecimal packageLpa;

    @Column(name = "placed_on", nullable = false)
    private LocalDate placedOn;

    public Long getId() { return id; }
    public Student getStudent() { return student; }
    public void setStudent(Student v) { this.student = v; }
    public Company getCompany() { return company; }
    public void setCompany(Company v) { this.company = v; }
    public Course getCourse() { return course; }
    public void setCourse(Course v) { this.course = v; }
    public String getJobTitle() { return jobTitle; }
    public void setJobTitle(String v) { this.jobTitle = v; }
    public BigDecimal getPackageLpa() { return packageLpa; }
    public void setPackageLpa(BigDecimal v) { this.packageLpa = v; }
    public LocalDate getPlacedOn() { return placedOn; }
    public void setPlacedOn(LocalDate v) { this.placedOn = v; }
}
