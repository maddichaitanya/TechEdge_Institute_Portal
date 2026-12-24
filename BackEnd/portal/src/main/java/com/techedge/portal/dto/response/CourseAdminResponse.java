package com.techedge.portal.dto.response;

import java.math.BigDecimal;

public record CourseAdminResponse(Long id, String code, String title, String description,
                                  String category, String level, Integer durationWeeks, BigDecimal fee, boolean active) {
}
