package com.techedge.portal.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ChangePasswordRequest(@NotBlank String currentPassword,
                                    @NotBlank
                                    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,}$",
                                            message = "must be at least 8 characters with a letter, a digit and a special character")
                                    String newPassword) {}
