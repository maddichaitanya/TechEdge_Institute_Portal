package com.techedge.portal.service.impl;

import com.techedge.portal.dto.request.ExamRequest;
import com.techedge.portal.dto.request.OptionRequest;
import com.techedge.portal.dto.request.QuestionRequest;
import com.techedge.portal.dto.response.ExamAdminResponse;
import com.techedge.portal.dto.response.ExamSummaryResponse;
import com.techedge.portal.dto.response.OptionAdminResponse;
import com.techedge.portal.dto.response.QuestionAdminResponse;
import com.techedge.portal.entity.*;
import com.techedge.portal.exception.ResourceNotFoundException;
import com.techedge.portal.exception.UnprocessableException;
import com.techedge.portal.repository.CourseRepository;
import com.techedge.portal.repository.ExamRepository;
import com.techedge.portal.repository.QuestionRepository;
import com.techedge.portal.repository.StudentRepository;
import com.techedge.portal.service.ExamRules;
import com.techedge.portal.service.ExamService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.util.List;

@Service
public class ExamServiceImpl implements ExamService {

    private final ExamRepository examRepository;
    private final QuestionRepository questionRepository;
    private final CourseRepository courseRepository;
    private final StudentRepository studentRepository;

    public ExamServiceImpl(ExamRepository examRepository, QuestionRepository questionRepository,
                           CourseRepository courseRepository, StudentRepository studentRepository) {
        this.examRepository = examRepository;
        this.questionRepository = questionRepository;
        this.courseRepository = courseRepository;
        this.studentRepository = studentRepository;
    }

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
        Exam saved = examRepository.save(e);
        return new ExamAdminResponse(saved.getId(), course.getId(), saved.getTitle(),
                saved.getDurationMinutes(), saved.getTotalMarks(), saved.getPassingMarks(), saved.isActive());
    }

    @Override
    @Transactional
    public QuestionAdminResponse addQuestion(Long examId, QuestionRequest r) {
        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Exam not found with id " + examId));

        long correctCount = r.options().stream().filter(OptionRequest::correct).count();
        if (correctCount != 1) {
            throw new UnprocessableException("Exactly one option must be marked correct");
        }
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
            q.addOption(option);                       // cascade saves the 4 options
        }
        Question saved = questionRepository.save(q);
        return new QuestionAdminResponse(saved.getId(), saved.getQuestionText(), saved.getMarks(),
                saved.getOptions().stream()
                        .map(o -> new OptionAdminResponse(o.getId(), o.getOptionText(), o.isCorrect()))
                        .toList());
    }

    private ExamSummaryResponse toSummary(Exam e) {
        return new ExamSummaryResponse(e.getId(), e.getTitle(), e.getCourse().getId(),
                e.getCourse().getTitle(), e.getDurationMinutes(), e.getTotalMarks(), e.getPassingMarks());
    }
}
