package com.techedge.portal.service;

import com.techedge.portal.dto.request.CourseFilter;
import com.techedge.portal.dto.response.CourseDetailResponse;
import com.techedge.portal.dto.response.CourseSummaryResponse;
import com.techedge.portal.dto.response.PageResponse;
import org.springframework.data.domain.Pageable;

public interface CourseService {
    PageResponse<CourseSummaryResponse> getActiveCourses(CourseFilter filter, Pageable pageable);
    CourseDetailResponse getCourseDetail(Long id);
}