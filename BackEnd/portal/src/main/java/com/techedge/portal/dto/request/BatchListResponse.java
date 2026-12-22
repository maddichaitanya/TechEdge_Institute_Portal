package com.techedge.portal.dto.request;

import java.time.LocalDate;

public record BatchListResponse(Long id, Long courseId, String courseTitle, String batchCode,
                                LocalDate startDate, LocalDate endDate, String timing, String mode, String trainerName,
                                Integer availableSeats, Integer totalSeats, String status) {
}
