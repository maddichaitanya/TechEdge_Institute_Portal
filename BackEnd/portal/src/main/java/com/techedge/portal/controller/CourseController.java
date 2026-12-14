package com.techedge.portal.controller;

import com.techedge.portal.dto.response.ApiResponse;
import com.techedge.portal.dto.response.CourseSummaryResponse;
import com.techedge.portal.dto.response.PageResponse;
import com.techedge.portal.service.CourseService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/courses")
public class CourseController {

    private final CourseService courseService;

    public CourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    @GetMapping
    public ApiResponse<PageResponse<CourseSummaryResponse>> list(
            @PageableDefault(size = 10, sort = "title") Pageable pageable) {
        return ApiResponse.ok("Courses fetched successfully",
                courseService.getActiveCourses(pageable));
    }
}