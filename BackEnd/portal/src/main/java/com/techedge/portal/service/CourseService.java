package com.techedge.portal.service;

import com.techedge.portal.dto.request.CourseFilter;
import com.techedge.portal.dto.request.CourseRequest;
import com.techedge.portal.dto.response.CourseAdminResponse;
import com.techedge.portal.dto.response.CourseDetailResponse;
import com.techedge.portal.dto.response.CourseSummaryResponse;
import com.techedge.portal.dto.response.PageResponse;
import org.springframework.data.domain.Pageable;

public interface CourseService {
    PageResponse<CourseSummaryResponse> getActiveCourses(CourseFilter filter, Pageable pageable);
    CourseDetailResponse getCourseDetail(Long id);

    PageResponse<CourseAdminResponse> getAllCourses(Pageable pageable);
    CourseAdminResponse create(CourseRequest request);
    CourseAdminResponse update(Long id, CourseRequest request);
    void deactivate(Long id);
    CourseAdminResponse activate(Long id);

}