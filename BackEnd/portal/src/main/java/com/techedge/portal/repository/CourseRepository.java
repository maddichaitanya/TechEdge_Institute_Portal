package com.techedge.portal.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.techedge.portal.entity.Course;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface CourseRepository extends JpaRepository<Course,Long>, JpaSpecificationExecutor<Course> {
	Page<Course> findByActiveTrue(Pageable pageable);
	boolean existsByCode(String code);
}
