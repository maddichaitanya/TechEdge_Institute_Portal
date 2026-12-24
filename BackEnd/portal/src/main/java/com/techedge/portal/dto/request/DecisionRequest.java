package com.techedge.portal.dto.request;

import jakarta.validation.constraints.Size;

public record DecisionRequest(@Size(max = 255) String remarks) {
}
