package com.techedge.portal.dto.request;

import com.techedge.portal.entity.CourseCategory;
import com.techedge.portal.entity.CourseLevel;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record CourseRequest(@NotBlank @Size(max = 20) String code,
                            @NotBlank @Size(max = 150) String title,
                            String description,
                            @NotNull CourseCategory category,
                            @NotNull @Min(1) Integer durationWeeks,
                            @NotNull @DecimalMin("0.01") BigDecimal fee,
                            @NotNull CourseLevel level) {
}
