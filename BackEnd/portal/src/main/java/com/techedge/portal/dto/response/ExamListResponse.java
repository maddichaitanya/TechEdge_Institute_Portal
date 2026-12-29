package com.techedge.portal.dto.response;

public record ExamListResponse(Long id, Long courseId, String courseTitle, String title,
                               Integer durationMinutes, Integer totalMarks, Integer passingMarks, boolean active,
                               long questionCount, long marksUsed, long attemptCount) {}