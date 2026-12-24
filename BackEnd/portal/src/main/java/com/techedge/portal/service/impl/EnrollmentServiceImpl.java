package com.techedge.portal.service.impl;

import com.techedge.portal.dto.request.ApplyRequest;
import com.techedge.portal.dto.request.PaymentRequest;
import com.techedge.portal.dto.response.EnrollmentResponse;
import com.techedge.portal.dto.response.PageResponse;
import com.techedge.portal.entity.*;
import com.techedge.portal.exception.BusinessRuleException;
import com.techedge.portal.exception.ResourceNotFoundException;
import com.techedge.portal.exception.UnprocessableException;
import com.techedge.portal.repository.BatchRepository;
import com.techedge.portal.repository.EnrollmentRepository;
import com.techedge.portal.repository.StudentRepository;
import com.techedge.portal.service.EnrollmentService;
import com.techedge.portal.service.PricingService;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class EnrollmentServiceImpl implements EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final StudentRepository studentRepository;
    private final BatchRepository batchRepository;
    private final PricingService pricingService;

    public EnrollmentServiceImpl(EnrollmentRepository enrollmentRepository,
                                 StudentRepository studentRepository,
                                 BatchRepository batchRepository,
                                 PricingService pricingService) {
        this.enrollmentRepository = enrollmentRepository;
        this.studentRepository = studentRepository;
        this.batchRepository = batchRepository;
        this.pricingService = pricingService;
    }

    // ---------- student actions ----------

    @Override
    @Transactional
    public EnrollmentResponse apply(Long userId, ApplyRequest r) {
        Student student = studentRepository.findByUserId(userId)
                .orElseThrow(() -> new AccessDeniedException("Only students can apply to a batch"));
        Batch batch = batchRepository.findById(r.batchId())
                .orElseThrow(() -> new ResourceNotFoundException("Batch not found with id " + r.batchId()));

        if (batch.getStatus() == BatchStatus.COMPLETED) {
            throw new BusinessRuleException("This batch has already ended");
        }
        if (enrollmentRepository.existsByStudentIdAndBatchId(student.getId(), batch.getId())) {
            throw new BusinessRuleException("Already applied to this batch");
        }
        if (batch.getAvailableSeats() <= 0) {
            throw new BusinessRuleException("No seats available in this batch");
        }

        Course course = batch.getCourse();
        List<Offer> live = pricingService.liveOffers(course.getId());
        Offer offer;
        if (r.couponCode() != null && !r.couponCode().isBlank()) {
            String code = r.couponCode().trim();
            // must be live AND linked to this course, both are covered by the live list
            offer = live.stream()
                    .filter(o -> code.equalsIgnoreCase(o.getCouponCode()))
                    .findFirst()
                    .orElseThrow(() -> new BusinessRuleException("Coupon is not valid for this course"));
        } else {
            offer = pricingService.bestOffer(live).orElse(null);   // same rule as the course page
        }

        BigDecimal original = course.getFee();
        BigDecimal payable = offer == null ? original : pricingService.applyDiscount(original, offer);

        Enrollment e = new Enrollment();
        e.setStudent(student);
        e.setBatch(batch);
        e.setStatus(EnrollmentStatus.APPLIED);
        e.setAppliedAt(LocalDateTime.now());
        e.setOriginalFee(original);
        e.setPayableFee(payable);
        e.setAppliedOffer(offer == null ? null : offer.getTitle());
        e.setFeePaid(BigDecimal.ZERO);
        // seats are NOT touched here, they are held at approval
        return toResponse(enrollmentRepository.save(e));
    }

    @Override
    @Transactional(readOnly = true)
    public List<EnrollmentResponse> myEnrollments(Long userId) {
        Student student = studentRepository.findByUserId(userId)
                .orElseThrow(() -> new AccessDeniedException("Only students have enrollments"));
        return enrollmentRepository.findByStudentIdOrderByAppliedAtDesc(student.getId()).stream()
                .map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public EnrollmentResponse getOne(Long id, Long userId, boolean admin) {
        Enrollment e = load(id);
        if (!admin) checkOwner(e, userId);
        return toResponse(e);
    }

    @Override
    @Transactional
    public void withdraw(Long id, Long userId) {
        Enrollment e = load(id);
        checkOwner(e, userId);
        if (e.getStatus() != EnrollmentStatus.APPLIED) {
            throw new BusinessRuleException("Only applications in APPLIED status can be withdrawn");
        }
        enrollmentRepository.delete(e);        // APPLIED holds no seat, so nothing to return
    }

    // ---------- admin actions ----------

    @Override
    @Transactional(readOnly = true)
    public PageResponse<EnrollmentResponse> list(EnrollmentStatus status, Long batchId, Pageable pageable) {
        Specification<Enrollment> spec = (root, q, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (status != null)  p.add(cb.equal(root.get("status"), status));
            if (batchId != null) p.add(cb.equal(root.get("batch").get("id"), batchId));
            return cb.and(p.toArray(new Predicate[0]));
        };
        return PageResponse.from(enrollmentRepository.findAll(spec, pageable).map(this::toResponse));
    }

    @Override
    @Transactional
    public EnrollmentResponse approve(Long id, String remarks) {
        return toResponse(transition(load(id), EnrollmentStatus.APPROVED, remarks));
    }

    @Override
    @Transactional
    public EnrollmentResponse reject(Long id, String remarks) {
        return toResponse(transition(load(id), EnrollmentStatus.REJECTED, remarks));
    }

    @Override
    @Transactional
    public EnrollmentResponse changeStatus(Long id, EnrollmentStatus status, String remarks) {
        return toResponse(transition(load(id), status, remarks));
    }

    @Override
    @Transactional
    public EnrollmentResponse recordPayment(Long id, PaymentRequest r) {
        Enrollment e = load(id);
        EnrollmentStatus s = e.getStatus();
        if (s != EnrollmentStatus.APPROVED && s != EnrollmentStatus.ACTIVE && s != EnrollmentStatus.COMPLETED) {
            throw new BusinessRuleException("Payment can be recorded only after the enrollment is approved");
        }
        BigDecimal total = e.getFeePaid().add(r.amount());
        if (total.compareTo(e.getPayableFee()) > 0) {
            throw new UnprocessableException("Payment exceeds the payable fee. Remaining balance: "
                    + e.getPayableFee().subtract(e.getFeePaid()));
        }
        e.setFeePaid(total);
        e.setPaymentRef(r.paymentRef().trim());
        return toResponse(e);
    }

    // ---------- the heart of the module ----------

    /** One place where every status change and its seat effect happens. */
    private Enrollment transition(Enrollment e, EnrollmentStatus target, String remarks) {
        EnrollmentStatus from = e.getStatus();
        if (!from.canMoveTo(target)) {
            throw new BusinessRuleException("Cannot move enrollment from " + from + " to " + target);
        }
        Long batchId = e.getBatch().getId();

        if (target == EnrollmentStatus.APPROVED) {
            if (batchRepository.decrementSeat(batchId) == 0) {
                throw new BusinessRuleException("No seats available in this batch");
            }
        } else if (from.holdsSeat()
                && (target == EnrollmentStatus.REJECTED || target == EnrollmentStatus.DROPPED)) {
            batchRepository.incrementSeat(batchId);              // seat goes back to the pool
        }

        e.setStatus(target);
        if (remarks != null && !remarks.isBlank()) e.setRemarks(remarks.trim());
        if (target == EnrollmentStatus.APPROVED || target == EnrollmentStatus.REJECTED) {
            e.setDecidedAt(LocalDateTime.now());
        }
        return e;     // saved automatically at commit (dirty checking)
    }

    // ---------- helpers ----------

    private Enrollment load(Long id) {
        return enrollmentRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Enrollment not found with id " + id));
    }

    private void checkOwner(Enrollment e, Long userId) {
        if (!e.getStudent().getUser().getId().equals(userId)) {
            throw new AccessDeniedException("This enrollment belongs to another student");
        }
    }

    private EnrollmentResponse toResponse(Enrollment e) {
        return new EnrollmentResponse(e.getId(), e.getBatch().getId(), e.getBatch().getBatchCode(),
                e.getBatch().getCourse().getTitle(), e.getStudent().getId(),
                e.getStudent().getUser().getFullName(), e.getStatus().name(),
                e.getAppliedAt(), e.getDecidedAt(), e.getOriginalFee(), e.getPayableFee(),
                e.getFeePaid(), e.getAppliedOffer(), e.getPaymentRef(), e.getRemarks());
    }
}