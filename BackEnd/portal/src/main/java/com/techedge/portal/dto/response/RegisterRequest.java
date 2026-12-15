package com.techedge.portal.dto.response;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
	@NotBlank @Size(min=3, max=100) String fullName,
	@NotBlank @Email @Size(max=150) String email,
	@NotBlank
	@Pattern(regexp="^(?=.*[A-Za-z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,}$",
            message ="password must be greater than 8 character ")
	String password,
	@NotBlank @Pattern(regexp = "\\d{10}", message = "must be exactly 10 digits") String phone,
	@Size(max = 100) String qualification,
	@Min(1980) @Max(2100) Integer graduationYear,
	@Size(max = 80) String city) {}