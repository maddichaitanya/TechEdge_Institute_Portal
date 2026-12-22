package com.techedge.portal.dto.request;

import java.math.BigDecimal;
import java.time.LocalDate;

public record OfferDetailResponse(Long id, String title, String description,
                                  BigDecimal discountPercent, String couponCode,
                                  LocalDate validFrom, LocalDate validTo, boolean active, boolean live) {
}
