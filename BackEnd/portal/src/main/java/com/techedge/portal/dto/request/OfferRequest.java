package com.techedge.portal.dto.request;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record OfferRequest(@NotBlank @Size(max = 150) String title,
                           String description,
                           @NotNull @DecimalMin("0.01") @DecimalMax("100.00") BigDecimal discountPercent,
                           @Size(max = 30) String couponCode,
                           @NotNull LocalDate validFrom,
                           @NotNull LocalDate validTo) {
}
