package com.techedge.portal.service;

import com.techedge.portal.dto.request.FeedbackRequest;
import com.techedge.portal.dto.response.FeedbackResponse;
import com.techedge.portal.dto.response.PageResponse;
import org.springframework.data.domain.Pageable;

public interface FeedbackService {
    PageResponse<FeedbackResponse> listApproved(Pageable pageable);
    PageResponse<FeedbackResponse> listPending(Pageable pageable);
    FeedbackResponse submit(Long userId, FeedbackRequest request);
    FeedbackResponse approve(Long id);
    void delete(Long id, Long userId, boolean admin);
}
