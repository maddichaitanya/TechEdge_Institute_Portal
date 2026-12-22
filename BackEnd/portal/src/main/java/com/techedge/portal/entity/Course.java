package com.techedge.portal.entity;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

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

	@ManyToMany
	@JoinTable(name="course_offers",
			joinColumns = @JoinColumn(name="course_id"),
			inverseJoinColumns = @JoinColumn(name="offer_id"))
	private Set<Offer> offers=new HashSet<>();


	public Long getId() {

        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public CourseCategory getCategory() {
        return category;
    }

    public void setCategory(CourseCategory category) {
        this.category = category;
    }

    public Integer getDurationWeeks() {
        return durationWeeks;
    }

    public void setDurationWeeks(Integer durationWeeks) {
        this.durationWeeks = durationWeeks;
    }

    public BigDecimal getFee() {
        return fee;
    }

    public void setFee(BigDecimal fee) {
        this.fee = fee;
    }

    public CourseLevel getLevel() {
        return level;
    }

    public void setLevel(CourseLevel level) {
        this.level = level;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Set<Offer> getOffers() {
        return offers;
    }

    public void setOffers(Set<Offer> offers) {
        this.offers = offers;
    }
}
