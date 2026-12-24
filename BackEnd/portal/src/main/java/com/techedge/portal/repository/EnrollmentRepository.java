package com.techedge.portal.repository;

import com.techedge.portal.entity.Enrollment;
import com.techedge.portal.entity.EnrollmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository
        extends JpaRepository<Enrollment, Long>, JpaSpecificationExecutor<Enrollment> {

    boolean existsByStudentIdAndBatchId(Long studentId, Long batchId);

    // The entity graph loads batch, course, student and user in ONE query (avoids N+1)
    @EntityGraph(attributePaths = {"batch", "batch.course", "student", "student.user"})
    Optional<Enrollment> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"batch", "batch.course", "student", "student.user"})
    List<Enrollment> findByStudentIdOrderByAppliedAtDesc(Long studentId);

    @Override
    @EntityGraph(attributePaths = {"batch", "batch.course", "student", "student.user"})
    Page<Enrollment> findAll(Specification<Enrollment> spec, Pageable pageable);

    boolean existsByBatchCourseIdAndStatusIn(Long courseId, Collection<EnrollmentStatus> statuses);

    boolean existsByStudentIdAndBatchCourseIdAndStatusIn(
            Long studentId,
            Long courseId,
            Collection<EnrollmentStatus> statuses // or Collection<String> if status is a String
    );
}