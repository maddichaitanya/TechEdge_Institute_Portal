package com.techedge.portal.repository;

import com.techedge.portal.entity.Question;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    // questions and their options in ONE query (avoids N+1)
    @EntityGraph(attributePaths = "options")
    List<Question> findByExamIdOrderByIdAsc(Long examId);

    @Query("select coalesce(sum(q.marks), 0L) from Question q where q.exam.id = :examId")
    Long sumMarksByExamId(@Param("examId") Long examId);
}