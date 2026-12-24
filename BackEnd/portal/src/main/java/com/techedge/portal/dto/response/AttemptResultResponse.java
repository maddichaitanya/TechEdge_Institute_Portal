package com.techedge.portal.dto.response;

import java.time.LocalDateTime;
import java.util.List;

public record AttemptResultResponse(Long attemptId, String examTitle, String studentName,
                                    String status, Integer score, Integer totalMarks, double percentage, boolean passed,
                                    LocalDateTime startedAt, LocalDateTime submittedAt, List<ResultQuestion> questions) {}