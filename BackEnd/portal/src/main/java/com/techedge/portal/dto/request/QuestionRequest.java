package com.techedge.portal.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record QuestionRequest(
        @NotBlank String questionText,
        @NotNull @Min(1) Integer marks,
        @NotNull @Size(min = 4, max = 4) @Valid List<OptionRequest> options) {}

