package com.techedge.portal.service;

import com.techedge.portal.dto.response.CourseSummaryResponse;
import com.techedge.portal.dto.response.PageResponse;
import org.springframework.data.domain.Pageable;

public interface CourseService {
    PageResponse<CourseSummaryResponse> getActiveCourses(Pageable pageable);
}