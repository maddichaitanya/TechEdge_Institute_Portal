package com.techedge.portal.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "offers")
public class Offer {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "discount_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal discountPercentage;

    @Column(name = "coupon_code", unique = true, length = 30)
    private String couponCode;

    @Column(name = "valid_from", nullable = false)
    private LocalDate validFrom;

    @Column(name = "valid_to", nullable = false)
    private LocalDate validTo;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public BigDecimal getDiscountPercentage() { return discountPercentage; }
    public String getCouponCode() { return couponCode; }
    public LocalDate getValidFrom() { return validFrom; }
    public LocalDate getValidTo() { return validTo; }
    public boolean isActive() { return active; }

    public void setTitle(String v) { this.title = v; }
    public void setDescription(String v) { this.description = v; }
    public void setDiscountPercentage(BigDecimal v) { this.discountPercentage = v; }
    public void setCouponCode(String v) { this.couponCode = v; }
    public void setValidFrom(LocalDate v) { this.validFrom = v; }
    public void setValidTo(LocalDate v) { this.validTo = v; }
    public void setActive(boolean v) { this.active = v; }
}