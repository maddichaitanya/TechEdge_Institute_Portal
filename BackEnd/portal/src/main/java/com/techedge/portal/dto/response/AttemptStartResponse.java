package com.techedge.portal.dto.response;

import java.time.LocalDateTime;
import java.util.List;

public record AttemptStartResponse(Long attemptId, String examTitle, Integer durationMinutes,
                                   LocalDateTime startedAt, LocalDateTime expiresAt, LocalDateTime serverTime,
                                   Integer totalMarks, List<QuestionResponse> questions, List<SavedAnswer> savedAnswers) {}
