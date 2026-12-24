package com.techedge.portal.dto.response;

public record ExamAdminResponse(Long id, Long courseId, String title, Integer durationMinutes,
                                Integer totalMarks, Integer passingMarks, boolean active) {}