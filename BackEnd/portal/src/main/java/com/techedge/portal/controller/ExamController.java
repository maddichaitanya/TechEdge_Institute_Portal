package com.techedge.portal.controller;

import com.techedge.portal.dto.request.ExamRequest;
import com.techedge.portal.dto.request.QuestionRequest;
import com.techedge.portal.dto.response.*;
import com.techedge.portal.security.UserPrincipal;
import com.techedge.portal.service.AttemptService;
import com.techedge.portal.service.ExamService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.web.PageableDefault;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/exams")
public class ExamController {

    private final ExamService examService;
    private final AttemptService attemptService;

    public ExamController(ExamService examService, AttemptService attemptService) {
        this.examService = examService;
        this.attemptService = attemptService;
    }

    // ----- student -----

    @GetMapping
    public ApiResponse<List<ExamSummaryResponse>> list(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok("Exams fetched successfully", examService.availableForStudent(principal.id()));
    }

    @GetMapping("/{id}")
    public ApiResponse<ExamSummaryResponse> one(@PathVariable Long id) {
        return ApiResponse.ok("Exam fetched successfully", examService.getForStudent(id));
    }

    @PostMapping("/{id}/attempts")
    public ResponseEntity<ApiResponse<AttemptStartResponse>> start(@PathVariable Long id,
                                                                   @AuthenticationPrincipal UserPrincipal principal) {
        AttemptStartResponse body = attemptService.start(principal.id(), id);
        return ResponseEntity.created(URI.create("/api/v1/attempts/" + body.attemptId()))
                .body(ApiResponse.ok("Exam started", body));
    }

    // ----- admin -----

    @GetMapping("/all")
    public ApiResponse<List<ExamListResponse>> all() {
        return ApiResponse.ok("Exams fetched successfully", examService.listAll());
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ExamAdminResponse>> create(@Valid @RequestBody ExamRequest request) {
        ExamAdminResponse body = examService.createExam(request);
        return ResponseEntity.created(URI.create("/api/v1/exams/" + body.id()))
                .body(ApiResponse.ok("Exam created", body));
    }

    @PutMapping("/{id}")
    public ApiResponse<ExamAdminResponse> update(@PathVariable Long id, @Valid @RequestBody ExamRequest request) {
        return ApiResponse.ok("Exam updated", examService.updateExam(id, request));
    }

    @PatchMapping("/{id}/active")
    public ApiResponse<ExamAdminResponse> setActive(@PathVariable Long id, @Valid @RequestBody ActiveRequest request) {
        return ApiResponse.ok(request.active() ? "Exam activated" : "Exam deactivated",
                examService.setActive(id, request.active()));
    }

    @GetMapping("/{id}/questions")
    public ApiResponse<List<QuestionAdminResponse>> questions(@PathVariable Long id) {
        return ApiResponse.ok("Questions fetched successfully", examService.listQuestions(id));
    }

    @PostMapping("/{id}/questions")
    public ResponseEntity<ApiResponse<QuestionAdminResponse>> addQuestion(@PathVariable Long id,
                                                                          @Valid @RequestBody QuestionRequest request) {
        QuestionAdminResponse body = examService.addQuestion(id, request);
        return ResponseEntity.created(URI.create("/api/v1/exams/" + id + "/questions/" + body.id()))
                .body(ApiResponse.ok("Question added", body));
    }

    @PutMapping("/{id}/questions/{questionId}")
    public ApiResponse<QuestionAdminResponse> updateQuestion(@PathVariable Long id, @PathVariable Long questionId,
                                                             @Valid @RequestBody QuestionRequest request) {
        return ApiResponse.ok("Question updated", examService.updateQuestion(id, questionId, request));
    }

    @DeleteMapping("/{id}/questions/{questionId}")
    public ResponseEntity<Void> deleteQuestion(@PathVariable Long id, @PathVariable Long questionId) {
        examService.deleteQuestion(id, questionId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/attempts")
    public ApiResponse<PageResponse<AttemptSummaryResponse>> attempts(@PathVariable Long id,
                                                                      @PageableDefault(size = 10, sort = "startedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ApiResponse.ok("Attempts fetched successfully", attemptService.forExam(id, pageable));
    }
}
