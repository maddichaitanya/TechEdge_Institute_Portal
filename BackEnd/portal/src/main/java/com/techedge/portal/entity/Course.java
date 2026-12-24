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

    public void setCode(String v) {
        this.code = v;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String v) {
        this.title = v;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String v) {
        this.description = v;
    }

    public CourseCategory getCategory() {
        return category;
    }

    public void setCategory(CourseCategory v) {
        this.category = v;
    }

    public Integer getDurationWeeks() {
        return durationWeeks;
    }

    public void setDurationWeeks(Integer v) {
        this.durationWeeks = v;
    }

    public BigDecimal getFee() {
        return fee;
    }

    public void setFee(BigDecimal v) {
        this.fee = v;
    }

    public CourseLevel getLevel() {
        return level;
    }

    public void setLevel(CourseLevel v) {
        this.level = v;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean v) {
        this.active = v;
    }

    public Set<Offer> getOffers() {
        return offers;
    }

    public void setOffers(Set<Offer> offers) {
        this.offers = offers;
    }
}
