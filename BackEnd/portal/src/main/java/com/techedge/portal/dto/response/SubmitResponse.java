package com.techedge.portal.dto.response;

import java.time.LocalDateTime;

public record SubmitResponse(Long attemptId, String status, Integer score, Integer totalMarks,
                             double percentage, boolean passed, int correctCount, int wrongCount, int unansweredCount,
                             LocalDateTime submittedAt) {}
