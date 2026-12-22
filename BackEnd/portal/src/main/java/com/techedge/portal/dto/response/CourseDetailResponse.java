package com.techedge.portal.dto.response;

import java.math.BigDecimal;
import java.util.List;

public record CourseDetailResponse(
        Long id, String code, String title, String description, String category, String level,
        Integer durationWeeks, BigDecimal fee, BigDecimal discountedFee,
        List<TopicResponse> topics, List<BatchResponse> batches, List<OfferResponse> offers) {}
