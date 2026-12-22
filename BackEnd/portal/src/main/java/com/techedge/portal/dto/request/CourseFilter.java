package com.techedge.portal.dto.request;

import com.techedge.portal.entity.CourseCategory;
import com.techedge.portal.entity.CourseLevel;

import java.math.BigDecimal;

public record CourseFilter(
        CourseCategory category, CourseLevel level,
        BigDecimal minFee, BigDecimal maxFee, String search) {}
