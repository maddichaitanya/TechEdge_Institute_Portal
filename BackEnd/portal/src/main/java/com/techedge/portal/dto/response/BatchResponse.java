package com.techedge.portal.dto.response;

import java.time.LocalDate;

public record BatchResponse(
        Long id,String batchCode, LocalDate startDate,LocalDate endDate,
        String timing, String mode,String trainerName,
        Integer availableSeats, Integer totalSeats,
        String status) {}
