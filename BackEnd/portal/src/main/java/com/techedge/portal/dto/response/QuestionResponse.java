package com.techedge.portal.dto.response;

import java.util.List;

public record QuestionResponse(Long questionId, String questionText, Integer marks,
                               List<OptionResponse> options) {}