package com.techedge.portal.controller;

import com.techedge.portal.dto.request.CourseFilter;
import com.techedge.portal.dto.response.ApiResponse;
import com.techedge.portal.dto.response.CourseDetailResponse;
import com.techedge.portal.dto.response.CourseSummaryResponse;
import com.techedge.portal.dto.response.PageResponse;
import com.techedge.portal.entity.CourseCategory;
import com.techedge.portal.entity.CourseLevel;
import com.techedge.portal.service.CourseService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/v1/courses")
public class CourseController {

    private final CourseService courseService;

    public CourseController(CourseService courseService) { this.courseService = courseService; }

    @GetMapping
    public ApiResponse<PageResponse<CourseSummaryResponse>> list(
            @RequestParam(required = false) CourseCategory category,
            @RequestParam(required = false) CourseLevel level,
            @RequestParam(required = false) BigDecimal minFee,
            @RequestParam(required = false) BigDecimal maxFee,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 10, sort = "title") Pageable pageable) {
        CourseFilter filter = new CourseFilter(category, level, minFee, maxFee, search);
        return ApiResponse.ok("Courses fetched successfully",
                courseService.getActiveCourses(filter, pageable));
    }

    @GetMapping("/{id}")
    public ApiResponse<CourseDetailResponse> detail(@PathVariable Long id) {
        return ApiResponse.ok("Course fetched successfully", courseService.getCourseDetail(id));
    }
}