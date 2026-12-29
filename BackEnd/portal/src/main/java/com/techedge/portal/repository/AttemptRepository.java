package com.techedge.portal.repository;

import com.techedge.portal.entity.Attempt;
import com.techedge.portal.entity.AttemptStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AttemptRepository extends JpaRepository<Attempt, Long> {

    @EntityGraph(attributePaths = {"exam", "exam.course", "student", "student.user"})
    Optional<Attempt> findWithDetailsById(Long id);

    Optional<Attempt> findFirstByStudentIdAndExamIdAndStatus(Long studentId, Long examId, AttemptStatus status);

    @EntityGraph(attributePaths = {"exam", "student", "student.user"})
    List<Attempt> findByStudentIdOrderByStartedAtDesc(Long studentId);

    @EntityGraph(attributePaths = {"exam", "student", "student.user"})
    Page<Attempt> findByExamId(Long examId, Pageable pageable);

    boolean existsByExamId(Long examId);

    @Query("select a.exam.id as examId, count(a) as attemptCount from Attempt a group by a.exam.id")
    List<ExamAttemptCount> countByExam();
}