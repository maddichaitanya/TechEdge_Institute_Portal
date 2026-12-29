package com.techedge.portal.service;

import com.techedge.portal.dto.request.ExamRequest;
import com.techedge.portal.dto.request.QuestionRequest;
import com.techedge.portal.dto.response.ExamAdminResponse;
import com.techedge.portal.dto.response.ExamListResponse;
import com.techedge.portal.dto.response.ExamSummaryResponse;
import com.techedge.portal.dto.response.QuestionAdminResponse;

import java.util.List;

public interface ExamService {
    List<ExamSummaryResponse> availableForStudent(Long userId);
    ExamSummaryResponse getForStudent(Long examId);
    List<ExamListResponse> listAll();
    ExamAdminResponse createExam(ExamRequest request);
    ExamAdminResponse updateExam(Long examId, ExamRequest request);
    ExamAdminResponse setActive(Long examId, boolean active);
    List<QuestionAdminResponse> listQuestions(Long examId);
    QuestionAdminResponse addQuestion(Long examId, QuestionRequest request);
    QuestionAdminResponse updateQuestion(Long examId, Long questionId, QuestionRequest request);
    void deleteQuestion(Long examId, Long questionId);
}
