package com.techedge.portal.repository;

import com.techedge.portal.entity.Feedback;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {

    boolean existsByStudentIdAndCourseId(Long studentId, Long courseId);

    @EntityGraph(attributePaths = {"student", "student.user", "course"})
    Page<Feedback> findByApproved(boolean approved, Pageable pageable);

    @EntityGraph(attributePaths = {"student", "student.user", "course"})
    Optional<Feedback> findWithDetailsById(Long id);
}