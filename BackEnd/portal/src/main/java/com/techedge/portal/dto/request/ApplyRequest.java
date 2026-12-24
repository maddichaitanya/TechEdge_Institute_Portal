package com.techedge.portal.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ApplyRequest(@NotNull Long batchId, @Size(max = 30) String couponCode) {
}
