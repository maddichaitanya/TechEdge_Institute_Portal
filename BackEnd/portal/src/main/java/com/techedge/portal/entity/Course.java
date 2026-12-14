package com.techedge.portal.entity;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name="courses")
public class Course {

	@Id
	@GeneratedValue(strategy =GenerationType.IDENTITY)
	private Long id;
	
	@Column(nullable=false,unique=true,length=20)
	private String code;
	
	@Column(nullable=false,length=150)
	private String title;
	
	@Column(columnDefinition = "TEXT")
	private String description;
	
	 @Enumerated(EnumType.STRING)
	 @Column(nullable = false)
	 private CourseCategory category;
	 
	 @Column(name = "duration_weeks", nullable = false)
	 private Integer durationWeeks;
	
	 @Column(nullable = false, precision = 10, scale = 2)
	 private BigDecimal fee;
	 
	 @Enumerated(EnumType.STRING)
	 @Column(nullable=false)
	 private CourseLevel level;
	 
	 @Column(name = "is_active", nullable = false)
	 private boolean active;

	public Long getId() {
		return id;
	}

	public String getCode() {
		return code;
	}

	public String getTitle() {
		return title;
	}

	public String getDescription() {
		return description;
	}

	public CourseCategory getCategory() {
		return category;
	}

	public Integer getDurationWeeks() {
		return durationWeeks;
	}

	public BigDecimal getFee() {
		return fee;
	}

	public CourseLevel getLevel() {
		return level;
	}

	public boolean isActive() {
		return active;
	}
	 
	 
}
