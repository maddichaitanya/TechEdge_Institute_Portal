package com.techedge.portal.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EnrollmentResponse(
        Long id, Long batchId, String batchCode, String courseTitle,
        Long studentId, String studentName, String status,
        LocalDateTime appliedAt, LocalDateTime decidedAt,
        BigDecimal originalFee, BigDecimal payableFee, BigDecimal feePaid,
        String appliedOffer, String paymentRef, String remarks) {}
