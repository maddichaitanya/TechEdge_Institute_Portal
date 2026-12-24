package com.techedge.portal.dto.response;

import java.util.List;

public record ResultQuestion(Long questionId, String questionText, Integer marks,
                             Long selectedOptionId, Long correctOptionId, boolean correct, List<OptionResponse> options) {}
