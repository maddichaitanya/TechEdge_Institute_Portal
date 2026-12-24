package com.techedge.portal.service;

import com.techedge.portal.dto.request.ChangePasswordRequest;
import com.techedge.portal.dto.request.UpdateProfileRequest;
import com.techedge.portal.dto.response.AuthResponse;
import com.techedge.portal.dto.response.LoginRequest;
import com.techedge.portal.dto.response.ProfileResponse;
import com.techedge.portal.dto.response.RegisterRequest;
import com.techedge.portal.dto.response.RegisterResponse;

public interface AuthService {

	RegisterResponse register(RegisterRequest reg);
	AuthResponse login(LoginRequest req);
	AuthResponse refresh(String refreshToken);
	ProfileResponse me(Long userId);
	ProfileResponse updateProfile(Long userId, UpdateProfileRequest request);
	void changePassword(Long userId, ChangePasswordRequest request);
}
