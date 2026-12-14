package com.techedge.portal.service.impl;

import com.techedge.portal.dto.response.CourseSummaryResponse;
import com.techedge.portal.dto.response.PageResponse;
import com.techedge.portal.entity.Course;
import com.techedge.portal.repository.CourseRepository;
import com.techedge.portal.service.CourseService;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CourseServiceImpl implements CourseService {

    private final CourseRepository courseRepository;

    public CourseServiceImpl(CourseRepository courseRepository) {
        this.courseRepository = courseRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CourseSummaryResponse> getActiveCourses(Pageable pageable) {
        return PageResponse.from(
                courseRepository.findByActiveTrue(pageable).map(this::toSummary));
    }

    private CourseSummaryResponse toSummary(Course c) {
        return new CourseSummaryResponse(c.getId(), c.getCode(), c.getTitle(),
                c.getCategory().name(), c.getLevel().name(),
                c.getDurationWeeks(), c.getFee());
    }
}