package com.techedge.portal.dto.request;

import jakarta.validation.constraints.*;

public record UpdateProfileRequest(@NotBlank @Size(min = 3, max = 100) String fullName,
                                   @NotBlank @Pattern(regexp = "\\d{10}", message = "must be exactly 10 digits") String phone,
                                   @Size(max = 100) String qualification,
                                   @Min(1980) @Max(2100) Integer graduationYear,
                                   @Size(max = 80) String city) {
}
