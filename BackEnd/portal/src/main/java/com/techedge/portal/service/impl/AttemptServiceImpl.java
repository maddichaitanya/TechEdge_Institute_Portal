package com.techedge.portal.service.impl;

import com.techedge.portal.dto.request.AnswerItem;
import com.techedge.portal.dto.request.SaveAnswersRequest;
import com.techedge.portal.dto.response.*;
import com.techedge.portal.entity.*;
import com.techedge.portal.exception.BusinessRuleException;
import com.techedge.portal.exception.ResourceNotFoundException;
import com.techedge.portal.exception.UnprocessableException;
import com.techedge.portal.repository.*;
import com.techedge.portal.service.AttemptService;
import com.techedge.portal.service.ExamRules;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.techedge.portal.entity.Answer;
import com.techedge.portal.entity.Option;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class AttemptServiceImpl implements AttemptService {

    private final AttemptRepository attemptRepository;
    private final ExamRepository examRepository;
    private final QuestionRepository questionRepository;
    private final AnswerRepository answerRepository;
    private final StudentRepository studentRepository;
    private final EnrollmentRepository enrollmentRepository;

    public AttemptServiceImpl(AttemptRepository attemptRepository, ExamRepository examRepository,
                              QuestionRepository questionRepository, AnswerRepository answerRepository,
                              StudentRepository studentRepository, EnrollmentRepository enrollmentRepository) {
        this.attemptRepository = attemptRepository;
        this.examRepository = examRepository;
        this.questionRepository = questionRepository;
        this.answerRepository = answerRepository;
        this.studentRepository = studentRepository;
        this.enrollmentRepository = enrollmentRepository;
    }

    private record Tally(int score, int correct, int wrong, int unanswered) {}

    // ---------------- start ----------------

    @Override
    @Transactional
    public AttemptStartResponse start(Long userId, Long examId) {
        Student student = studentRepository.findByUserId(userId)
                .orElseThrow(() -> new AccessDeniedException("Only students can take exams"));
        Exam exam = examRepository.findWithCourseById(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Exam not found with id " + examId));

        if (!exam.isActive()) {
            throw new BusinessRuleException("This exam is not active");
        }
        if (!enrollmentRepository.existsByStudentIdAndBatchCourseIdAndStatusIn(
                student.getId(), exam.getCourse().getId(), ExamRules.ELIGIBLE_STATUSES)) {
            throw new BusinessRuleException(
                    "You must be an ACTIVE or COMPLETED student of this course to take the exam");
        }

        List<Question> questions = questionRepository.findByExamIdOrderByIdAsc(examId);
        if (questions.isEmpty()) {
            throw new BusinessRuleException("This exam has no questions yet");
        }
        int marksSum = questions.stream().mapToInt(Question::getMarks).sum();
        if (marksSum != exam.getTotalMarks()) {
            throw new BusinessRuleException("This exam is not ready: question marks add up to "
                    + marksSum + " but total marks is " + exam.getTotalMarks());
        }

        Optional<Attempt> open = attemptRepository.findFirstByStudentIdAndExamIdAndStatus(
                student.getId(), examId, AttemptStatus.IN_PROGRESS);
        if (open.isPresent()) {
            Attempt old = open.get();
            if (!isExpired(old)) {
                throw new BusinessRuleException(
                        "An attempt is already in progress. Resume attempt id " + old.getId());
            }
            finish(old, AttemptStatus.EXPIRED);       // its time ran out: close it, allow a new one
        }

        Attempt a = new Attempt();
        a.setStudent(student);
        a.setExam(exam);
        a.setStartedAt(LocalDateTime.now());           // the SERVER clock decides
        a.setStatus(AttemptStatus.IN_PROGRESS);
        a = attemptRepository.save(a);
        return toStart(a, exam, questions, List.of());
    }

    // ---------------- resume ----------------

    // noRollbackFor: when time is up we close the attempt AND throw 409.
    // Without it the "EXPIRED" update would be rolled back by the exception.
    @Override
    @Transactional(noRollbackFor = BusinessRuleException.class)
    public AttemptStartResponse resume(Long attemptId, Long userId) {
        Attempt a = loadOwned(attemptId, userId);
        requireInProgress(a);
        Exam exam = a.getExam();
        return toStart(a, exam, questionRepository.findByExamIdOrderByIdAsc(exam.getId()),
                answerRepository.findByAttemptId(a.getId()));
    }

    // ---------------- autosave ----------------

    @Override
    @Transactional(noRollbackFor = BusinessRuleException.class)
    public void saveAnswers(Long attemptId, Long userId, SaveAnswersRequest request) {
        Attempt a = loadOwned(attemptId, userId);
        requireInProgress(a);
        if (request == null || request.answers() == null || request.answers().isEmpty()) {
            throw new UnprocessableException("No answers supplied");
        }
        applyAnswers(a, request.answers());
    }

    // ---------------- submit ----------------

    @Override
    @Transactional(noRollbackFor = BusinessRuleException.class)
    public SubmitResponse submit(Long attemptId, Long userId, SaveAnswersRequest request) {
        Attempt a = loadOwned(attemptId, userId);
        if (a.getStatus() != AttemptStatus.IN_PROGRESS) {
            throw new BusinessRuleException(
                    "This attempt has already been " + a.getStatus().name().toLowerCase());
        }
        boolean late = isExpired(a);
        // a late submission only scores what was already saved
        if (!late && request != null && request.answers() != null && !request.answers().isEmpty()) {
            applyAnswers(a, request.answers());
        }
        Tally t = finish(a, late ? AttemptStatus.EXPIRED : AttemptStatus.SUBMITTED);
        Exam exam = a.getExam();
        return new SubmitResponse(a.getId(), a.getStatus().name(), t.score(), exam.getTotalMarks(),
                percentage(t.score(), exam.getTotalMarks()), t.score() >= exam.getPassingMarks(),
                t.correct(), t.wrong(), t.unanswered(), a.getSubmittedAt());
    }

    // ---------------- result ----------------

    @Override
    @Transactional(noRollbackFor = BusinessRuleException.class)
    public AttemptResultResponse result(Long attemptId, Long userId, boolean admin) {
        Attempt a = attemptRepository.findWithDetailsById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Attempt not found with id " + attemptId));
        if (!admin && !a.getStudent().getUser().getId().equals(userId)) {
            throw new AccessDeniedException("This attempt belongs to another student");
        }
        if (a.getStatus() == AttemptStatus.IN_PROGRESS) {
            if (!isExpired(a)) {
                throw new BusinessRuleException("The result is available only after the exam is submitted");
            }
            finish(a, AttemptStatus.EXPIRED);
        }

        Exam exam = a.getExam();
        List<Question> questions = questionRepository.findByExamIdOrderByIdAsc(exam.getId());
        Map<Long, Answer> answers = answersByQuestion(a.getId());

        List<ResultQuestion> rows = questions.stream().map(q -> {
            Answer an = answers.get(q.getId());
            Long selected = (an == null || an.getSelectedOption() == null) ? null : an.getSelectedOption().getId();
            Long correctId = q.getOptions().stream().filter(Option::isCorrect)
                    .map(Option::getId).findFirst().orElse(null);
            boolean ok = selected != null && selected.equals(correctId);
            List<OptionResponse> opts = q.getOptions().stream()
                    .map(o -> new OptionResponse(o.getId(), o.getOptionText())).toList();
            return new ResultQuestion(q.getId(), q.getQuestionText(), q.getMarks(), selected, correctId, ok, opts);
        }).toList();

        int score = a.getScore() == null ? 0 : a.getScore();   // the stored snapshot
        return new AttemptResultResponse(a.getId(), exam.getTitle(),
                a.getStudent().getUser().getFullName(), a.getStatus().name(), score, exam.getTotalMarks(),
                percentage(score, exam.getTotalMarks()), score >= exam.getPassingMarks(),
                a.getStartedAt(), a.getSubmittedAt(), rows);
    }

    // ---------------- lists ----------------

    @Override
    @Transactional
    public List<AttemptSummaryResponse> myAttempts(Long userId) {
        Student student = studentRepository.findByUserId(userId)
                .orElseThrow(() -> new AccessDeniedException("Only students have attempts"));
        List<Attempt> list = attemptRepository.findByStudentIdOrderByStartedAtDesc(student.getId());
        for (Attempt a : list) {
            if (a.getStatus() == AttemptStatus.IN_PROGRESS && isExpired(a)) {
                finish(a, AttemptStatus.EXPIRED);
            }
        }
        return list.stream().map(this::toSummary).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AttemptSummaryResponse> forExam(Long examId, Pageable pageable) {
        if (!examRepository.existsById(examId)) {
            throw new ResourceNotFoundException("Exam not found with id " + examId);
        }
        return PageResponse.from(attemptRepository.findByExamId(examId, pageable).map(this::toSummary));
    }

    // ---------------- helpers ----------------

    private Attempt loadOwned(Long attemptId, Long userId) {
        Attempt a = attemptRepository.findWithDetailsById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Attempt not found with id " + attemptId));
        if (!a.getStudent().getUser().getId().equals(userId)) {
            throw new AccessDeniedException("This attempt belongs to another student");
        }
        return a;
    }

    private void requireInProgress(Attempt a) {
        if (a.getStatus() != AttemptStatus.IN_PROGRESS) {
            throw new BusinessRuleException("This attempt is already " + a.getStatus());
        }
        if (isExpired(a)) {
            finish(a, AttemptStatus.EXPIRED);
            throw new BusinessRuleException("Time is up. The attempt was closed as EXPIRED");
        }
    }

    private LocalDateTime expiresAt(Attempt a) {
        return a.getStartedAt().plusMinutes(a.getExam().getDurationMinutes());
    }

    private boolean isExpired(Attempt a) {
        return LocalDateTime.now().isAfter(expiresAt(a));
    }

    private Tally finish(Attempt a, AttemptStatus status) {
        Tally t = score(a);
        a.setScore(t.score());
        a.setStatus(status);
        a.setSubmittedAt(LocalDateTime.now());
        return t;
    }

    private Tally score(Attempt a) {
        List<Question> questions = questionRepository.findByExamIdOrderByIdAsc(a.getExam().getId());
        Map<Long, Answer> answers = answersByQuestion(a.getId());
        int score = 0, correct = 0, wrong = 0, unanswered = 0;
        for (Question q : questions) {
            Answer an = answers.get(q.getId());
            if (an == null || an.getSelectedOption() == null) {
                unanswered++;                                  // no negative marking
            } else if (an.getSelectedOption().isCorrect()) {
                correct++;
                score += q.getMarks();
            } else {
                wrong++;
            }
        }
        return new Tally(score, correct, wrong, unanswered);
    }

    private Map<Long, Answer> answersByQuestion(Long attemptId) {
        Map<Long, Answer> map = new HashMap<>();
        for (Answer an : answerRepository.findByAttemptId(attemptId)) {
            map.put(an.getQuestion().getId(), an);
        }
        return map;
    }

    // upsert: re-sending an answer overwrites it (matches UNIQUE(attempt_id, question_id))
    private void applyAnswers(Attempt a, List<AnswerItem> items) {
        Map<Long, Question> questions = questionRepository.findByExamIdOrderByIdAsc(a.getExam().getId())
                .stream().collect(Collectors.toMap(Question::getId, q -> q));
        Map<Long, Answer> existing = answersByQuestion(a.getId());

        for (AnswerItem item : items) {
            Question q = questions.get(item.questionId());
            if (q == null) {
                throw new UnprocessableException(
                        "Question " + item.questionId() + " does not belong to this exam");
            }
            Option chosen = null;
            if (item.selectedOptionId() != null) {
                chosen = q.getOptions().stream()
                        .filter(o -> o.getId().equals(item.selectedOptionId()))
                        .findFirst()
                        .orElseThrow(() -> new UnprocessableException("Option " + item.selectedOptionId()
                                + " does not belong to question " + q.getId()));
            }
            Answer ans = existing.get(q.getId());
            if (ans == null) {
                ans = new Answer();
                ans.setAttempt(a);
                ans.setQuestion(q);
                existing.put(q.getId(), ans);
            }
            ans.setSelectedOption(chosen);
            answerRepository.save(ans);
        }
    }

    private double percentage(int score, int total) {
        return total == 0 ? 0.0 : Math.round(score * 10000.0 / total) / 100.0;
    }

    // NOTE: OptionResponse has no "correct" field, answers never leave the server here
    private AttemptStartResponse toStart(Attempt a, Exam exam, List<Question> questions, List<Answer> answers) {
        List<QuestionResponse> qs = questions.stream()
                .map(q -> new QuestionResponse(q.getId(), q.getQuestionText(), q.getMarks(),
                        q.getOptions().stream()
                                .map(o -> new OptionResponse(o.getId(), o.getOptionText())).toList()))
                .toList();
        List<SavedAnswer> saved = answers.stream()
                .map(an -> new SavedAnswer(an.getQuestion().getId(),
                        an.getSelectedOption() == null ? null : an.getSelectedOption().getId()))
                .toList();
        return new AttemptStartResponse(a.getId(), exam.getTitle(), exam.getDurationMinutes(),
                a.getStartedAt(), expiresAt(a), LocalDateTime.now(), exam.getTotalMarks(), qs, saved);
    }

    private AttemptSummaryResponse toSummary(Attempt a) {
        Exam e = a.getExam();
        Boolean passed = a.getScore() == null ? null : a.getScore() >= e.getPassingMarks();
        return new AttemptSummaryResponse(a.getId(), e.getId(), e.getTitle(),
                a.getStudent().getUser().getFullName(), a.getStatus().name(), a.getScore(),
                e.getTotalMarks(), passed, a.getStartedAt(), a.getSubmittedAt());
    }
}