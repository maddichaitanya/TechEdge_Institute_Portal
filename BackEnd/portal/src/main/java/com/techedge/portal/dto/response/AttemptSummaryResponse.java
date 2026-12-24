package com.techedge.portal.dto.response;

import java.time.LocalDateTime;

public record AttemptSummaryResponse(Long attemptId, Long examId, String examTitle,
                                     String studentName, String status, Integer score, Integer totalMarks, Boolean passed,
                                     LocalDateTime startedAt, LocalDateTime submittedAt) {}
