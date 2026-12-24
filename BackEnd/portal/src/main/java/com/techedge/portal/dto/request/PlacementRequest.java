package com.techedge.portal.dto.request;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PlacementRequest(@NotNull Long studentId,
                               @NotNull Long companyId,
                               Long courseId,
                               @NotBlank @Size(max = 120) String jobTitle,
                               @DecimalMin("0.01") @DecimalMax("999.99") BigDecimal packageLpa,
                               @NotNull LocalDate placedOn) {
}
