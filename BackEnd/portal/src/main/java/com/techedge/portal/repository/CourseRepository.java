package com.techedge.portal.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.techedge.portal.entity.Course;

public interface CourseRepository extends JpaRepository<Course,Long>{

	Page<Course> findByActiveTrue(Pageable pageable);
}
