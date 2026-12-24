package com.techedge.portal.service.impl;

import com.techedge.portal.dto.request.FeedbackRequest;
import com.techedge.portal.dto.response.FeedbackResponse;
import com.techedge.portal.dto.response.PageResponse;
import com.techedge.portal.entity.*;
import com.techedge.portal.exception.BusinessRuleException;
import com.techedge.portal.exception.ResourceNotFoundException;
import com.techedge.portal.repository.*;
import com.techedge.portal.service.FeedbackService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class FeedbackServiceImpl implements FeedbackService {

    private final FeedbackRepository feedbackRepository;
    private final PlacementRepository placementRepository;
    private final StudentRepository studentRepository;
    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;

    public FeedbackServiceImpl(FeedbackRepository feedbackRepository, PlacementRepository placementRepository,
                               StudentRepository studentRepository, CourseRepository courseRepository,
                               EnrollmentRepository enrollmentRepository) {
        this.feedbackRepository = feedbackRepository;
        this.placementRepository = placementRepository;
        this.studentRepository = studentRepository;
        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<FeedbackResponse> listApproved(Pageable pageable) {
        return toPage(feedbackRepository.findByApproved(true, pageable));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<FeedbackResponse> listPending(Pageable pageable) {
        return toPage(feedbackRepository.findByApproved(false, pageable));
    }

    @Override
    @Transactional
    public FeedbackResponse submit(Long userId, FeedbackRequest r) {
        Student student = studentRepository.findByUserId(userId)       // student id comes from the token
                .orElseThrow(() -> new AccessDeniedException("Only students can submit feedback"));
        Course course = courseRepository.findById(r.courseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id " + r.courseId()));

        boolean completed = enrollmentRepository.existsByStudentIdAndBatchCourseIdAndStatusIn(
                student.getId(), course.getId(), List.of(EnrollmentStatus.COMPLETED));
        if (!completed) {
            throw new BusinessRuleException("You can review a course only after you have completed it");
        }
        if (feedbackRepository.existsByStudentIdAndCourseId(student.getId(), course.getId())) {
            throw new BusinessRuleException("You have already reviewed this course");
        }

        Feedback f = new Feedback();
        f.setStudent(student);
        f.setCourse(course);
        f.setRating(r.rating());
        f.setComments(r.comments());
        f.setApproved(false);                    // a student can never self-publish
        f.setCreatedAt(LocalDateTime.now());
        Feedback saved = feedbackRepository.save(f);
        return toResponse(saved, placedAtFor(List.of(student)));
    }

    @Override
    @Transactional
    public FeedbackResponse approve(Long id) {
        Feedback f = load(id);
        if (f.isApproved()) {
            throw new BusinessRuleException("Feedback is already approved");
        }
        f.setApproved(true);
        return toResponse(f, placedAtFor(List.of(f.getStudent())));
    }

    @Override
    @Transactional
    public void delete(Long id, Long userId, boolean admin) {
        Feedback f = load(id);
        if (!admin && !f.getStudent().getUser().getId().equals(userId)) {
            throw new AccessDeniedException("This feedback belongs to another student");
        }
        feedbackRepository.delete(f);
    }

    // ---------- helpers ----------

    private Feedback load(Long id) {
        return feedbackRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback not found with id " + id));
    }

    private PageResponse<FeedbackResponse> toPage(Page<Feedback> page) {
        Map<Long, String> placed = placedAtFor(page.getContent().stream().map(Feedback::getStudent).toList());
        return PageResponse.from(page.map(f -> toResponse(f, placed)));
    }

    // One query for the whole page: student id -> company of the most recent placement.
    // Students who were never placed simply have no entry, so placedAt stays null.
    private Map<Long, String> placedAtFor(List<Student> students) {
        Set<Long> ids = students.stream().map(Student::getId).collect(Collectors.toSet());
        Map<Long, String> map = new HashMap<>();
        if (ids.isEmpty()) return map;
        for (Placement p : placementRepository.findByStudentIdInOrderByPlacedOnDesc(ids)) {
            map.putIfAbsent(p.getStudent().getId(), p.getCompany().getName());
        }
        return map;
    }

    private FeedbackResponse toResponse(Feedback f, Map<Long, String> placed) {
        return new FeedbackResponse(f.getId(), f.getStudent().getUser().getFullName(),
                f.getCourse().getTitle(), f.getRating(), f.getComments(), f.getCreatedAt(),
                placed.get(f.getStudent().getId()), f.isApproved());
    }
}