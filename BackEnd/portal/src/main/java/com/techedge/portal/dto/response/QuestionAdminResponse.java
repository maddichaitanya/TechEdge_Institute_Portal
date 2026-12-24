package com.techedge.portal.dto.response;

import java.util.List;

public record QuestionAdminResponse(Long id, String questionText, Integer marks,
                                    List<OptionAdminResponse> options) {}