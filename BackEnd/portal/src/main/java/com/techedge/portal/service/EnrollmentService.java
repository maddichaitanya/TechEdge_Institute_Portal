package com.techedge.portal.service;

import com.techedge.portal.dto.request.ApplyRequest;
import com.techedge.portal.dto.request.PaymentRequest;
import com.techedge.portal.dto.response.EnrollmentResponse;
import com.techedge.portal.dto.response.PageResponse;
import com.techedge.portal.entity.EnrollmentStatus;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface EnrollmentService {
    EnrollmentResponse apply(Long userId, ApplyRequest request);
    List<EnrollmentResponse> myEnrollments(Long userId);
    EnrollmentResponse getOne(Long id, Long userId, boolean admin);
    void withdraw(Long id, Long userId);
    PageResponse<EnrollmentResponse> list(EnrollmentStatus status, Long batchId, Pageable pageable);
    EnrollmentResponse approve(Long id, String remarks);
    EnrollmentResponse reject(Long id, String remarks);
    EnrollmentResponse changeStatus(Long id, EnrollmentStatus status, String remarks);
    EnrollmentResponse recordPayment(Long id, PaymentRequest request);
}
