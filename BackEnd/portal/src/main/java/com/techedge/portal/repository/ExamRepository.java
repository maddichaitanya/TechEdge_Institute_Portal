package com.techedge.portal.repository;

import com.techedge.portal.entity.EnrollmentStatus;
import com.techedge.portal.entity.Exam;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ExamRepository extends JpaRepository<Exam, Long> {

    @EntityGraph(attributePaths = "course")
    Optional<Exam> findWithCourseById(Long id);

    // Active exams of courses where the student is ACTIVE or COMPLETED
    @Query("""
           select e from Exam e join fetch e.course
           where e.active = true and e.course.id in (
               select en.batch.course.id from Enrollment en
               where en.student.id = :studentId and en.status in :statuses)
           order by e.id
           """)
    List<Exam> findAvailableForStudent(@Param("studentId") Long studentId,
                                       @Param("statuses") Collection<EnrollmentStatus> statuses);

    @EntityGraph(attributePaths = "course")
    List<Exam> findAllByOrderByIdDesc();
}