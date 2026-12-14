package com.techedge.portal.dto.response;

import java.time.LocalDateTime;
import java.util.List;

public record ErrorResponse(
        boolean success, String message, List<FieldError> errors,
        LocalDateTime timestamp, String path) {

    public static ErrorResponse of(String message, String path) {
        return new ErrorResponse(false, message, null, LocalDateTime.now(), path);
    }

    public static ErrorResponse of(String message, List<FieldError> errors, String path) {
        return new ErrorResponse(false, message, errors, LocalDateTime.now(), path);
    }
}