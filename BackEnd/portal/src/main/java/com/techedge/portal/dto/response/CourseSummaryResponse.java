package com.techedge.portal.dto.response;

import java.math.BigDecimal;

public record CourseSummaryResponse(
        Long id, String code, String title, String category,
        String level, Integer durationWeeks, BigDecimal fee,
        BigDecimal discountFee, String activeOfferTitle, long upcomingBatchCount) {
}