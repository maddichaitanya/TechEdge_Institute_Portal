package com.techedge.portal.dto.request;

import jakarta.validation.constraints.NotNull;

public record AnswerItem(@NotNull Long questionId, Long selectedOptionId) {}
