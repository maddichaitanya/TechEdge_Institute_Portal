package com.techedge.portal.dto.request;

import com.techedge.portal.entity.BatchMode;
import com.techedge.portal.entity.BatchStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record BatchRequest(@NotNull Long courseId,
                           @NotBlank @Size(max = 30) String batchCode,
                           @NotNull LocalDate startDate,
                           @NotNull LocalDate endDate,
                           @Size(max = 50) String timing,
                           @NotNull BatchMode mode,
                           @Size(max = 100) String trainerName,
                           @NotNull @Min(1) Integer totalSeats,
                           BatchStatus status) {}
