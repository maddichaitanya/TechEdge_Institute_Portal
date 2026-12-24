package com.techedge.portal.dto.response;

import java.math.BigDecimal;

public record PlacementStatsResponse(long totalPlaced, long hiringPartners,
                                     BigDecimal highestPackageLpa, BigDecimal averagePackageLpa, long placementsThisYear) {}