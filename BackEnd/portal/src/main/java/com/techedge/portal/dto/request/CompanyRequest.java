package com.techedge.portal.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CompanyRequest(@NotBlank @Size(max = 150) String name,
                             @Size(max = 100) String industry,
                             @Size(max = 255) String website,
                             @Size(max = 255) String logoUrl) {
}
