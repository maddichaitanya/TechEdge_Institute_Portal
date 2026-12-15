package com.techedge.portal.dto.response;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record LoginRequest(
		@NotBlank String email,
		@NotNull String password) {
}
