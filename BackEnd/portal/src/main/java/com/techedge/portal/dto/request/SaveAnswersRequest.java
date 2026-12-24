package com.techedge.portal.dto.request;

import jakarta.validation.Valid;

import java.util.List;

public record SaveAnswersRequest(@Valid List<AnswerItem> answers) {}