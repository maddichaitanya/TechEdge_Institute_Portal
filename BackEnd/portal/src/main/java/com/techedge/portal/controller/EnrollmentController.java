package com.techedge.portal.controller;

import com.techedge.portal.dto.request.ApplyRequest;
import com.techedge.portal.dto.request.DecisionRequest;
import com.techedge.portal.dto.request.PaymentRequest;
import com.techedge.portal.dto.request.StatusChangeRequest;
import com.techedge.portal.dto.response.ApiResponse;
import com.techedge.portal.dto.response.EnrollmentResponse;
import com.techedge.portal.dto.response.PageResponse;
import com.techedge.portal.entity.EnrollmentStatus;
import com.techedge.portal.security.UserPrincipal;
import com.techedge.portal.service.EnrollmentService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/enrollments")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    public EnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<EnrollmentResponse>> apply(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ApplyRequest request) {
        EnrollmentResponse body = enrollmentService.apply(principal.id(), request);
        return ResponseEntity.created(URI.create("/api/v1/enrollments/" + body.id()))
                .body(ApiResponse.ok("Application submitted", body));
    }

    @GetMapping("/my")
    public ApiResponse<List<EnrollmentResponse>> mine(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok("Enrollments fetched successfully",
                enrollmentService.myEnrollments(principal.id()));
    }

    @GetMapping("/{id}")
    public ApiResponse<EnrollmentResponse> one(@PathVariable Long id,
                                               @AuthenticationPrincipal UserPrincipal principal) {
        boolean admin = "ADMIN".equals(principal.role());
        return ApiResponse.ok("Enrollment fetched successfully",
                enrollmentService.getOne(id, principal.id(), admin));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> withdraw(@PathVariable Long id,
                                         @AuthenticationPrincipal UserPrincipal principal) {
        enrollmentService.withdraw(id, principal.id());
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ApiResponse<PageResponse<EnrollmentResponse>> list(
            @RequestParam(required = false) EnrollmentStatus status,
            @RequestParam(required = false) Long batchId,
            @PageableDefault(size = 10, sort = "appliedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ApiResponse.ok("Enrollments fetched successfully",
                enrollmentService.list(status, batchId, pageable));
    }

    @PostMapping("/{id}/approve")
    public ApiResponse<EnrollmentResponse> approve(@PathVariable Long id,
                                                   @Valid @RequestBody(required = false) DecisionRequest request) {
        return ApiResponse.ok("Enrollment approved",
                enrollmentService.approve(id, request == null ? null : request.remarks()));
    }

    @PostMapping("/{id}/reject")
    public ApiResponse<EnrollmentResponse> reject(@PathVariable Long id,
                                                  @Valid @RequestBody(required = false) DecisionRequest request) {
        return ApiResponse.ok("Enrollment rejected",
                enrollmentService.reject(id, request == null ? null : request.remarks()));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<EnrollmentResponse> changeStatus(@PathVariable Long id,
                                                        @Valid @RequestBody StatusChangeRequest request) {
        return ApiResponse.ok("Status updated",
                enrollmentService.changeStatus(id, request.status(), request.remarks()));
    }

    @PostMapping("/{id}/payment")
    public ApiResponse<EnrollmentResponse> payment(@PathVariable Long id,
                                                   @Valid @RequestBody PaymentRequest request) {
        return ApiResponse.ok("Payment recorded", enrollmentService.recordPayment(id, request));
    }
}