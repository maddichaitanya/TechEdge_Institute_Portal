package com.techedge.portal.service.impl;

import com.techedge.portal.dto.request.ChangePasswordRequest;
import com.techedge.portal.dto.request.UpdateProfileRequest;
import com.techedge.portal.exception.UnprocessableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.techedge.portal.dto.response.AuthResponse;
import com.techedge.portal.dto.response.LoginRequest;
import com.techedge.portal.dto.response.ProfileResponse;
import com.techedge.portal.dto.response.RegisterRequest;
import com.techedge.portal.dto.response.RegisterResponse;
import com.techedge.portal.dto.response.UserSummary;
import com.techedge.portal.entity.Role;
import com.techedge.portal.entity.Student;
import com.techedge.portal.entity.User;
import com.techedge.portal.exception.BusinessRuleException;
import com.techedge.portal.exception.ResourceNotFoundException;
import com.techedge.portal.repository.StudentRepository;
import com.techedge.portal.repository.UserRepository;
import com.techedge.portal.security.JwtTokenProvider;
import com.techedge.portal.service.AuthService;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;

@Service
public class AuthServiceImpl implements AuthService {
	
	 private final UserRepository userRepository;
	 private final StudentRepository studentRepository;
	 private final PasswordEncoder passwordEncoder;
	 private final JwtTokenProvider tokenProvider;
	
	public AuthServiceImpl(UserRepository userRepository, StudentRepository studentRepository,
            PasswordEncoder passwordEncoder, JwtTokenProvider tokenProvider) {
			this.userRepository = userRepository;
			this.studentRepository = studentRepository;
			this.passwordEncoder = passwordEncoder;
			this.tokenProvider = tokenProvider;
}

	@Override
	@Transactional 
	public RegisterResponse register(RegisterRequest req) {
		String email = req.email().trim().toLowerCase();
		if (userRepository.existsByEmail(email)) {
            throw new BusinessRuleException("Email is already registered");   // 409
        }
		
		User user = new User();
        user.setFullName(req.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setPhone(req.phone());
        user.setRole(Role.STUDENT);          // never taken from the request
        user = userRepository.save(user);
        
        Student student=new Student();
        
        student.setUser(user);
        student.setQualification(req.qualification());
        student.setGraduationYear(req.graduationYear());
        student.setCity(req.city());
        studentRepository.save(student);
        
		return new RegisterResponse(user.getId(),user.getEmail(),user.getRole().name());
	}

	@Override
	@Transactional(readOnly=true)
	public AuthResponse login(LoginRequest request) {
		User user=userRepository.findByEmail(request.email().trim().toLowerCase()).orElse(null);
		
		if(user==null || !user.isActive() 
				|| !passwordEncoder.matches(request.password(),user.getPasswordHash())) {
			throw new BadCredentialsException("Invalid email or password");
		}
		
		return tokens(user, tokenProvider.generateAccessToken(user));
	}

	private AuthResponse tokens(User user, String accessToken) {
		return new AuthResponse(tokenProvider.generateAccessToken(user), accessToken,
				tokenProvider.accessExpirySeconds(),
				new UserSummary(user.getId(), user.getFullName(),user.getRole().name()));
	}

	@Override
	@Transactional(readOnly=true)
	public AuthResponse refresh(String refreshToken) {
		try {
			Claims claims=tokenProvider.parse(refreshToken);
			if(!"refresh".equals(claims.get("type",String.class))) {
				throw new BadCredentialsException("Invalid refresh Token");
			}
			User user=userRepository.findById(Long.valueOf(claims.getSubject()))
					.filter(User::isActive)
					.orElseThrow(()-> new BadCredentialsException("Invalid refresh Token"));
			return tokens(user, refreshToken);
		}catch(JwtException | IllegalArgumentException ex) {
			throw new BadCredentialsException("Invalid or expired refresh Token");
		}
		
	}

	@Override
	@Transactional(readOnly=true)
	public ProfileResponse me(Long userId) {
		
		User u=userRepository.findById(userId).
				orElseThrow(()-> new ResourceNotFoundException("User not found"));
		
		Student s=studentRepository.findByUserId(userId).orElse(null);
		
		return new ProfileResponse(u.getId(), u.getFullName(), u.getEmail(), u.getPhone(),
				u.getRole().name(),
				s == null ? null : s.getQualification(),
				s== null ? null : s.getGraduationYear(),
				s== null ? null : s.getCity());
	}

	@Override
	@Transactional
	public ProfileResponse updateProfile(Long userId, UpdateProfileRequest r) {
		User u = userRepository.findById(userId)
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));
		u.setFullName(r.fullName().trim());
		u.setPhone(r.phone());
		// admins have no students row, so only update it when it exists
		studentRepository.findByUserId(userId).ifPresent(s -> {
			s.setQualification(r.qualification());
			s.setGraduationYear(r.graduationYear());
			s.setCity(r.city());
		});
		return me(userId);
	}

	@Override
	@Transactional
	public void changePassword(Long userId, ChangePasswordRequest r) {
		User u = userRepository.findById(userId)
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));
		if (!passwordEncoder.matches(r.currentPassword(), u.getPasswordHash())) {
			throw new UnprocessableException("Current password is incorrect");
		}
		if (r.currentPassword().equals(r.newPassword())) {
			throw new UnprocessableException("New password must be different from the current password");
		}
		u.setPasswordHash(passwordEncoder.encode(r.newPassword()));
	}
}
