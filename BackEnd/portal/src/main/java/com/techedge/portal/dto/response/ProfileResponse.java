package com.techedge.portal.dto.response;

public record ProfileResponse(Long id, String fullName, String email, String phone, String role,
        String qualification, Integer graduationYear, String city) {}
