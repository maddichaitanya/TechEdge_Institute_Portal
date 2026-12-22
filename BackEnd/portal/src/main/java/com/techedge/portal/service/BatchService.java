package com.techedge.portal.service;

import com.techedge.portal.dto.request.BatchListResponse;
import com.techedge.portal.dto.request.BatchRequest;
import com.techedge.portal.dto.response.PageResponse;
import com.techedge.portal.entity.BatchMode;
import com.techedge.portal.entity.BatchStatus;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface BatchService {
    PageResponse<BatchListResponse> list(BatchStatus status, BatchMode mode, Pageable pageable);
    List<BatchListResponse> listForCourse(Long courseId);
    BatchListResponse create(BatchRequest request);
    BatchListResponse update(Long id, BatchRequest request);
}