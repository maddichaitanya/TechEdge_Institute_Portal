package com.techedge.portal.dto.request;

import com.techedge.portal.entity.EnrollmentStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StatusChangeRequest(@NotNull EnrollmentStatus status, @Size(max = 255) String remarks) {
}
