package com.techedge.portal.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "enrollments")
public class Enrollment {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batch_id", nullable = false)
    private Batch batch;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EnrollmentStatus status = EnrollmentStatus.APPLIED;

    @Column(name = "applied_at")
    private LocalDateTime appliedAt;

    @Column(name = "decided_at")
    private LocalDateTime decidedAt;

    @Column(name = "fee_paid", precision = 10, scale = 2)
    private BigDecimal feePaid = BigDecimal.ZERO;

    @Column(name = "payment_ref", length = 60)
    private String paymentRef;

    @Column(length = 255)
    private String remarks;

    @Column(name = "original_fee", nullable = false, precision = 10, scale = 2)
    private BigDecimal originalFee;

    @Column(name = "payable_fee", nullable = false, precision = 10, scale = 2)
    private BigDecimal payableFee;

    @Column(name = "applied_offer", length = 150)
    private String appliedOffer;

    public Long getId() { return id; }
    public Student getStudent() { return student; }
    public void setStudent(Student v) { this.student = v; }
    public Batch getBatch() { return batch; }
    public void setBatch(Batch v) { this.batch = v; }
    public EnrollmentStatus getStatus() { return status; }
    public void setStatus(EnrollmentStatus v) { this.status = v; }
    public LocalDateTime getAppliedAt() { return appliedAt; }
    public void setAppliedAt(LocalDateTime v) { this.appliedAt = v; }
    public LocalDateTime getDecidedAt() { return decidedAt; }
    public void setDecidedAt(LocalDateTime v) { this.decidedAt = v; }
    public BigDecimal getFeePaid() { return feePaid; }
    public void setFeePaid(BigDecimal v) { this.feePaid = v; }
    public String getPaymentRef() { return paymentRef; }
    public void setPaymentRef(String v) { this.paymentRef = v; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String v) { this.remarks = v; }
    public BigDecimal getOriginalFee() { return originalFee; }
    public void setOriginalFee(BigDecimal v) { this.originalFee = v; }
    public BigDecimal getPayableFee() { return payableFee; }
    public void setPayableFee(BigDecimal v) { this.payableFee = v; }
    public String getAppliedOffer() { return appliedOffer; }
    public void setAppliedOffer(String v) { this.appliedOffer = v; }
}