package com.techedge.portal.service;

import com.techedge.portal.dto.request.SaveAnswersRequest;
import com.techedge.portal.dto.response.*;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface AttemptService {
    AttemptStartResponse start(Long userId, Long examId);
    AttemptStartResponse resume(Long attemptId, Long userId);
    void saveAnswers(Long attemptId, Long userId, SaveAnswersRequest request);
    SubmitResponse submit(Long attemptId, Long userId, SaveAnswersRequest request);
    AttemptResultResponse result(Long attemptId, Long userId, boolean admin);
    List<AttemptSummaryResponse> myAttempts(Long userId);
    PageResponse<AttemptSummaryResponse> forExam(Long examId, Pageable pageable);
}
