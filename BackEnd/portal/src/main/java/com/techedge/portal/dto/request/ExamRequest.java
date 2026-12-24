package com.techedge.portal.dto.request;

import jakarta.validation.constraints.*;

public record ExamRequest(
        @NotNull Long courseId,
        @NotBlank @Size(max = 150) String title,
        @NotNull @Min(1) @Max(300) Integer durationMinutes,
        @NotNull @Min(1) Integer totalMarks,
        @NotNull @Min(0) Integer passingMarks) {}