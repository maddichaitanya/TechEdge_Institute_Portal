package com.techedge.portal.controller;

import com.techedge.portal.dto.request.BatchListResponse;
import com.techedge.portal.dto.request.BatchRequest;
import com.techedge.portal.dto.response.ApiResponse;
import com.techedge.portal.dto.response.PageResponse;
import com.techedge.portal.entity.BatchMode;
import com.techedge.portal.entity.BatchStatus;
import com.techedge.portal.service.BatchService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;


@RestController
@RequestMapping("/api/v1")
public class BatchController {

    private final BatchService batchService;

    public BatchController(BatchService batchService) { this.batchService = batchService; }

    @GetMapping("/batches")
    public ApiResponse<PageResponse<BatchListResponse>> list(
            @RequestParam(required = false) BatchStatus status,
            @RequestParam(required = false) BatchMode mode,
            @PageableDefault(size = 10, sort = "startDate") Pageable pageable) {
        return ApiResponse.ok("Batches fetched successfully", batchService.list(status, mode, pageable));
    }

    @GetMapping("/courses/{courseId}/batches")
    public ApiResponse<List<BatchListResponse>> forCourse(@PathVariable Long courseId) {
        return ApiResponse.ok("Batches fetched successfully", batchService.listForCourse(courseId));
    }

    @PostMapping("/batches")
    public ResponseEntity<ApiResponse<BatchListResponse>> create(@Valid @RequestBody BatchRequest request) {
        BatchListResponse body = batchService.create(request);
        return ResponseEntity.created(URI.create("/api/v1/batches/" + body.id()))
                .body(ApiResponse.ok("Batch created", body));
    }

    @PutMapping("/batches/{id}")
    public ApiResponse<BatchListResponse> update(@PathVariable Long id,
                                                 @Valid @RequestBody BatchRequest request) {
        return ApiResponse.ok("Batch updated", batchService.update(id, request));
    }
}
