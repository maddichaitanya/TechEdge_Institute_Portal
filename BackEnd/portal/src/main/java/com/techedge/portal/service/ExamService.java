package com.techedge.portal.service;

import com.techedge.portal.dto.request.ExamRequest;
import com.techedge.portal.dto.request.QuestionRequest;
import com.techedge.portal.dto.response.ExamAdminResponse;
import com.techedge.portal.dto.response.ExamSummaryResponse;
import com.techedge.portal.dto.response.QuestionAdminResponse;

import java.util.List;

public interface ExamService {

    List<ExamSummaryResponse> availableForStudent(Long userId);
    ExamSummaryResponse getForStudent(Long examId);
    ExamAdminResponse createExam(ExamRequest request);
    QuestionAdminResponse addQuestion(Long examId, QuestionRequest request);
}
