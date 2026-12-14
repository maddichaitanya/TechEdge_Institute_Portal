package com.techedge.portal.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.techedge.portal.dto.response.ApiResponse;
import com.techedge.portal.exception.BusinessRuleException;
import com.techedge.portal.exception.ResourceNotFoundException;
import com.techedge.portal.exception.UnprocessableException;

@RestController
@RequestMapping("api/v1/test")
public class TestController {

	@GetMapping("/ok")
	public ApiResponse<String> ok(){
		return ApiResponse.ok("It is Working", "hello");
	}
	
	@GetMapping("/missing")
	public String missing() {
		throw new ResourceNotFoundException("Cource not found");
	}
	
	@GetMapping("/conflit")
	public String conflit() {
		throw new BusinessRuleException("Agganist the business rules");
	}
	
	@GetMapping("/Boom")
	public String boom() {
		throw new UnprocessableException("Boom exception");
	}
}
