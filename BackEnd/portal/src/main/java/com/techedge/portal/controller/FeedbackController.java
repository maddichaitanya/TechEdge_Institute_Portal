package com.techedge.portal.controller;

import com.techedge.portal.dto.request.FeedbackRequest;
import com.techedge.portal.dto.response.ApiResponse;
import com.techedge.portal.dto.response.FeedbackResponse;
import com.techedge.portal.dto.response.PageResponse;
import com.techedge.portal.security.UserPrincipal;
import com.techedge.portal.service.FeedbackService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/feedback")
public class FeedbackController {

    private final FeedbackService feedbackService;

    public FeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @GetMapping
    public ApiResponse<PageResponse<FeedbackResponse>> approved(
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ApiResponse.ok("Feedback fetched successfully", feedbackService.listApproved(pageable));
    }

    @GetMapping("/pending")
    public ApiResponse<PageResponse<FeedbackResponse>> pending(
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.ASC) Pageable pageable) {
        return ApiResponse.ok("Pending feedback fetched successfully", feedbackService.listPending(pageable));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<FeedbackResponse>> submit(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody FeedbackRequest request) {
        FeedbackResponse body = feedbackService.submit(principal.id(), request);
        return ResponseEntity.created(URI.create("/api/v1/feedback/" + body.id()))
                .body(ApiResponse.ok("Feedback submitted and awaiting approval", body));
    }

    @PatchMapping("/{id}/approve")
    public ApiResponse<FeedbackResponse> approve(@PathVariable Long id) {
        return ApiResponse.ok("Feedback approved", feedbackService.approve(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id,
                                       @AuthenticationPrincipal UserPrincipal principal) {
        feedbackService.delete(id, principal.id(), "ADMIN".equals(principal.role()));
        return ResponseEntity.noContent().build();
    }
}
