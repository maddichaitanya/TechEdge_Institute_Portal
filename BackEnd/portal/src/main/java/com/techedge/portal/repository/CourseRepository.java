package com.techedge.portal.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.techedge.portal.entity.Course;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CourseRepository extends JpaRepository<Course,Long>, JpaSpecificationExecutor<Course> {

	Page<Course> findByActiveTrue(Pageable pageable);
	boolean existsByCode(String code);

	@Query("select c from Course c join c.offers o where o.id = :offerId order by c.title")
    List<Course> findByOfferId(@Param("offerId") Long offerId);


}
