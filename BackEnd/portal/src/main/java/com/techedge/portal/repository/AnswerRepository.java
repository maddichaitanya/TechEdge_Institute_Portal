package com.techedge.portal.repository;

import com.techedge.portal.entity.Answer;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnswerRepository extends JpaRepository<Answer, Long> {

    @EntityGraph(attributePaths = {"question", "selectedOption"})
    List<Answer> findByAttemptId(Long attemptId);
}