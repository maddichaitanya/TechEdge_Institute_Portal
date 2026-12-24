package com.techedge.portal.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record PaymentRequest(@NotNull @DecimalMin("0.01") BigDecimal amount,
                             @NotBlank @Size(max = 60) String paymentRef) {
}
