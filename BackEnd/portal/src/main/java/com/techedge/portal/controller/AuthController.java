package com.techedge.portal.controller;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.techedge.portal.dto.response.ApiResponse;
import com.techedge.portal.dto.response.AuthResponse;
import com.techedge.portal.dto.response.LoginRequest;
import com.techedge.portal.dto.response.ProfileResponse;
import com.techedge.portal.dto.response.RefreshRequest;
import com.techedge.portal.dto.response.RegisterRequest;
import com.techedge.portal.dto.response.RegisterResponse;
import com.techedge.portal.security.UserPrincipal;
import com.techedge.portal.service.AuthService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

	private final AuthService authService;
	
	 public AuthController(AuthService authService) { this.authService = authService; }
	
	   @PostMapping("/register")
	    public ResponseEntity<ApiResponse<RegisterResponse>> register(@Valid @RequestBody RegisterRequest req) {
	        RegisterResponse body = authService.register(req);
	        return ResponseEntity.created(URI.create("/api/v1/auth/me"))
	                .body(ApiResponse.ok("Registration successful", body));
	    }
	   
	   @PostMapping("/login")
	   public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest req) {
	        return ApiResponse.ok("Login successful", authService.login(req));
	    }
	   
	   @PostMapping("/refresh")
	    public ApiResponse<AuthResponse> refresh(@Valid @RequestBody RefreshRequest req) {
	        return ApiResponse.ok("Token refreshed", authService.refresh(req.refreshToken()));
	    }
	   
	   @GetMapping("/me")
	    public ApiResponse<ProfileResponse> me(@AuthenticationPrincipal UserPrincipal principal) {
	        return ApiResponse.ok("Profile fetched", authService.me(principal.id()));
	    }
}
