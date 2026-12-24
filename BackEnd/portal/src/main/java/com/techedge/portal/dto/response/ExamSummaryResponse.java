package com.techedge.portal.dto.response;

public record ExamSummaryResponse(Long id, String title, Long courseId, String courseTitle,
                                  Integer durationMinutes, Integer totalMarks, Integer passingMarks) {}