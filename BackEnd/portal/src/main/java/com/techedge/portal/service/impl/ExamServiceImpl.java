package com.techedge.portal.service.impl;

import com.techedge.portal.dto.request.ExamRequest;
import com.techedge.portal.dto.request.OptionRequest;
import com.techedge.portal.dto.request.QuestionRequest;
import com.techedge.portal.dto.response.*;
import com.techedge.portal.entity.*;
import com.techedge.portal.exception.BusinessRuleException;
import com.techedge.portal.exception.ResourceNotFoundException;
import com.techedge.portal.exception.UnprocessableException;
import com.techedge.portal.repository.*;
import com.techedge.portal.service.ExamRules;
import com.techedge.portal.service.ExamService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ExamServiceImpl implements ExamService {

    private final ExamRepository examRepository;
    private final QuestionRepository questionRepository;
    private final CourseRepository courseRepository;
    private final StudentRepository studentRepository;
    private final AttemptRepository attemptRepository;

    public ExamServiceImpl(ExamRepository examRepository, QuestionRepository questionRepository,
                           CourseRepository courseRepository, StudentRepository studentRepository,
                           AttemptRepository attemptRepository) {
        this.examRepository = examRepository;
        this.questionRepository = questionRepository;
        this.courseRepository = courseRepository;
        this.studentRepository = studentRepository;
        this.attemptRepository = attemptRepository;
    }

    // ---------------- student side (unchanged) ----------------

    @Override
    @Transactional(readOnly = true)
    public List<ExamSummaryResponse> availableForStudent(Long userId) {
        Student student = studentRepository.findByUserId(userId)
                .orElseThrow(() -> new AccessDeniedException("Only students can view exams"));
        return examRepository.findAvailableForStudent(student.getId(), ExamRules.ELIGIBLE_STATUSES)
                .stream().map(this::toSummary).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ExamSummaryResponse getForStudent(Long examId) {
        Exam exam = examRepository.findWithCourseById(examId)
                .filter(Exam::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Exam not found with id " + examId));
        return toSummary(exam);
    }

    // ---------------- admin: exams ----------------

    @Override
    @Transactional(readOnly = true)
    public List<ExamListResponse> listAll() {
        Map<Long, ExamQuestionStats> stats = questionRepository.statsByExam().stream()
                .collect(Collectors.toMap(ExamQuestionStats::getExamId, s -> s));
        Map<Long, Long> attempts = attemptRepository.countByExam().stream()
                .collect(Collectors.toMap(ExamAttemptCount::getExamId, ExamAttemptCount::getAttemptCount));

        return examRepository.findAllByOrderByIdDesc().stream().map(e -> {
            ExamQuestionStats s = stats.get(e.getId());
            long questions = s == null ? 0 : s.getQuestionCount();
            long marks = (s == null || s.getMarksUsed() == null) ? 0 : s.getMarksUsed();
            return new ExamListResponse(e.getId(), e.getCourse().getId(), e.getCourse().getTitle(),
                    e.getTitle(), e.getDurationMinutes(), e.getTotalMarks(), e.getPassingMarks(),
                    e.isActive(), questions, marks, attempts.getOrDefault(e.getId(), 0L));
        }).toList();
    }

    @Override
    @Transactional
    public ExamAdminResponse createExam(ExamRequest r) {
        Course course = courseRepository.findById(r.courseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id " + r.courseId()));
        if (r.passingMarks() > r.totalMarks()) {
            throw new UnprocessableException("Passing marks cannot be greater than total marks");
        }
        Exam e = new Exam();
        e.setCourse(course);
        e.setTitle(r.title().trim());
        e.setDurationMinutes(r.durationMinutes());
        e.setTotalMarks(r.totalMarks());
        e.setPassingMarks(r.passingMarks());
        e.setActive(true);
        return toAdminExam(examRepository.save(e));
    }

    @Override
    @Transactional
    public ExamAdminResponse updateExam(Long examId, ExamRequest r) {
        Exam e = findExam(examId);                       // the course never changes, so courseId is ignored
        if (r.passingMarks() > r.totalMarks()) {
            throw new UnprocessableException("Passing marks cannot be greater than total marks");
        }
        long used = questionRepository.sumMarksByExamId(examId);
        if (r.totalMarks() < used) {
            throw new UnprocessableException("Total marks cannot be less than the " + used
                    + " marks already used by questions");
        }
        boolean rulesChanged = !r.durationMinutes().equals(e.getDurationMinutes())
                || !r.totalMarks().equals(e.getTotalMarks())
                || !r.passingMarks().equals(e.getPassingMarks());
        if (rulesChanged && attemptRepository.existsByExamId(examId)) {
            throw new BusinessRuleException(
                    "Students have already attempted this exam, so duration and marks can no longer be changed");
        }
        e.setTitle(r.title().trim());
        e.setDurationMinutes(r.durationMinutes());
        e.setTotalMarks(r.totalMarks());
        e.setPassingMarks(r.passingMarks());
        return toAdminExam(e);                           // saved automatically at commit
    }

    @Override
    @Transactional
    public ExamAdminResponse setActive(Long examId, boolean active) {
        Exam e = findExam(examId);
        e.setActive(active);
        return toAdminExam(e);
    }

    // ---------------- admin: questions ----------------

    @Override
    @Transactional(readOnly = true)
    public List<QuestionAdminResponse> listQuestions(Long examId) {
        if (!examRepository.existsById(examId)) {
            throw new ResourceNotFoundException("Exam not found with id " + examId);
        }
        return questionRepository.findByExamIdOrderByIdAsc(examId).stream().map(this::toAdminQuestion).toList();
    }

    @Override
    @Transactional
    public QuestionAdminResponse addQuestion(Long examId, QuestionRequest r) {
        Exam exam = findExam(examId);
        requireOneCorrect(r);
        long used = questionRepository.sumMarksByExamId(examId);
        if (used + r.marks() > exam.getTotalMarks()) {
            throw new UnprocessableException("Question marks exceed the exam total: "
                    + used + " of " + exam.getTotalMarks() + " marks already used");
        }
        Question q = new Question();
        q.setExam(exam);
        q.setQuestionText(r.questionText().trim());
        q.setMarks(r.marks());
        for (OptionRequest o : r.options()) {
            Option option = new Option();
            option.setOptionText(o.optionText().trim());
            option.setCorrect(o.correct());
            q.addOption(option);                         // cascade saves the 4 options
        }
        return toAdminQuestion(questionRepository.save(q));
    }

    @Override
    @Transactional
    public QuestionAdminResponse updateQuestion(Long examId, Long questionId, QuestionRequest r) {
        Exam exam = findExam(examId);
        Question q = findQuestion(examId, questionId);
        requireNoAttempts(examId);
        requireOneCorrect(r);

        long usedByOthers = questionRepository.sumMarksByExamId(examId) - q.getMarks();
        if (usedByOthers + r.marks() > exam.getTotalMarks()) {
            throw new UnprocessableException("Question marks exceed the exam total: "
                    + usedByOthers + " of " + exam.getTotalMarks() + " marks are used by the other questions");
        }
        List<Option> options = q.getOptions();
        if (options.size() != r.options().size()) {
            throw new BusinessRuleException("This question does not have exactly "
                    + r.options().size() + " options and cannot be edited");
        }
        q.setQuestionText(r.questionText().trim());
        q.setMarks(r.marks());
        for (int i = 0; i < options.size(); i++) {       // update in place: same rows, same ids
            options.get(i).setOptionText(r.options().get(i).optionText().trim());
            options.get(i).setCorrect(r.options().get(i).correct());
        }
        return toAdminQuestion(q);
    }

    @Override
    @Transactional
    public void deleteQuestion(Long examId, Long questionId) {
        Question q = findQuestion(examId, questionId);
        requireNoAttempts(examId);
        questionRepository.delete(q);                    // the 4 options are removed with it
    }

    // ---------------- helpers ----------------

    private Exam findExam(Long id) {
        return examRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Exam not found with id " + id));
    }

    private Question findQuestion(Long examId, Long questionId) {
        return questionRepository.findById(questionId)
                .filter(q -> q.getExam().getId().equals(examId))
                .orElseThrow(() -> new ResourceNotFoundException("Question not found in this exam"));
    }

    private void requireOneCorrect(QuestionRequest r) {
        if (r.options().stream().filter(OptionRequest::correct).count() != 1) {
            throw new UnprocessableException("Exactly one option must be marked correct");
        }
    }

    private void requireNoAttempts(Long examId) {
        if (attemptRepository.existsByExamId(examId)) {
            throw new BusinessRuleException(
                    "Students have already attempted this exam, so its questions can no longer be changed");
        }
    }

    private ExamSummaryResponse toSummary(Exam e) {
        return new ExamSummaryResponse(e.getId(), e.getTitle(), e.getCourse().getId(),
                e.getCourse().getTitle(), e.getDurationMinutes(), e.getTotalMarks(), e.getPassingMarks());
    }

    private ExamAdminResponse toAdminExam(Exam e) {
        return new ExamAdminResponse(e.getId(), e.getCourse().getId(), e.getTitle(),
                e.getDurationMinutes(), e.getTotalMarks(), e.getPassingMarks(), e.isActive());
    }

    private QuestionAdminResponse toAdminQuestion(Question q) {
        return new QuestionAdminResponse(q.getId(), q.getQuestionText(), q.getMarks(),
                q.getOptions().stream()
                        .map(o -> new OptionAdminResponse(o.getId(), o.getOptionText(), o.isCorrect()))
                        .toList());
    }
}