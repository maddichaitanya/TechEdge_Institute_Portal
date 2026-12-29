package com.techedge.portal.controller;

import com.techedge.portal.dto.request.CourseFilter;
import com.techedge.portal.dto.request.CourseRequest;
import com.techedge.portal.dto.response.*;
import com.techedge.portal.entity.CourseCategory;
import com.techedge.portal.entity.CourseLevel;
import com.techedge.portal.service.CourseService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.net.URI;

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

    @GetMapping("/all")
    public ApiResponse<PageResponse<CourseAdminResponse>> listAll(
            @PageableDefault(size = 10, sort = "id") Pageable pageable) {
        return ApiResponse.ok("Courses fetched successfully", courseService.getAllCourses(pageable));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CourseAdminResponse>> create(@Valid @RequestBody CourseRequest request) {
        CourseAdminResponse body = courseService.create(request);
        return ResponseEntity.created(URI.create("/api/v1/courses/" + body.id()))
                .body(ApiResponse.ok("Course created", body));
    }

    @PutMapping("/{id}")
    public ApiResponse<CourseAdminResponse> update(@PathVariable Long id,
                                                   @Valid @RequestBody CourseRequest request) {
        return ApiResponse.ok("Course updated", courseService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deactivate(@PathVariable Long id) {
        courseService.deactivate(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/activate")
    public ApiResponse<CourseAdminResponse> activate(@PathVariable Long id) {
        return ApiResponse.ok("Course activated", courseService.activate(id));
    }
}