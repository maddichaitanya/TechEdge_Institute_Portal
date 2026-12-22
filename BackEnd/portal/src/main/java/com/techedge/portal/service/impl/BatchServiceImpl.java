package com.techedge.portal.service.impl;

import com.techedge.portal.dto.request.BatchListResponse;
import com.techedge.portal.dto.request.BatchRequest;
import com.techedge.portal.dto.response.PageResponse;
import com.techedge.portal.entity.Batch;
import com.techedge.portal.entity.BatchMode;
import com.techedge.portal.entity.BatchStatus;
import com.techedge.portal.entity.Course;
import com.techedge.portal.exception.BusinessRuleException;
import com.techedge.portal.exception.ResourceNotFoundException;
import com.techedge.portal.exception.UnprocessableException;
import com.techedge.portal.repository.BatchRepository;
import com.techedge.portal.repository.CourseRepository;
import com.techedge.portal.service.BatchService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import jakarta.persistence.criteria.Predicate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BatchServiceImpl implements BatchService {

    private final BatchRepository batchRepository;
    private final CourseRepository courseRepository;

    public BatchServiceImpl(BatchRepository batchRepository, CourseRepository courseRepository) {
        this.batchRepository = batchRepository;
        this.courseRepository = courseRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<BatchListResponse> list(BatchStatus status, BatchMode mode, Pageable pageable) {
        Specification<Batch> spec = (root, q, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (status != null) p.add(cb.equal(root.get("status"), status));
            if (mode != null)   p.add(cb.equal(root.get("mode"), mode));
            return cb.and(p.toArray(new Predicate[0]));
        };
        return PageResponse.from(batchRepository.findAll(spec, pageable).map(this::toResponse));
    }

    @Override
    @Transactional(readOnly=true)
    public List<BatchListResponse> listForCourse(Long courseId) {
        if (!courseRepository.existsById(courseId)) {
            throw new ResourceNotFoundException("Course not found with id " + courseId);
        }
        return batchRepository.findByCourseIdOrderByStartDateAsc(courseId).stream()
                .map(this::toResponse).toList();
    }

    @Override
    @Transactional
    public BatchListResponse create(BatchRequest r) {
        Course course = courseRepository.findById(r.courseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id " + r.courseId()));
        if (r.startDate().isBefore(LocalDate.now())) {
            throw new UnprocessableException("Batch start date cannot be in the past");
        }
        if (r.endDate().isBefore(r.startDate())) {
            throw new UnprocessableException("End date cannot be before start date");
        }
        String code = r.batchCode().trim();
        if (batchRepository.existsByBatchCode(code)) {
            throw new BusinessRuleException("Batch code already exists");
        }
        Batch b = new Batch();
        b.setCourse(course);
        b.setBatchCode(code);
        b.setStartDate(r.startDate());
        b.setEndDate(r.endDate());
        b.setTiming(r.timing());
        b.setMode(r.mode());
        b.setTrainerName(r.trainerName());
        b.setTotalSeats(r.totalSeats());
        b.setAvailableSeats(r.totalSeats());          // a new batch starts with all seats free
        b.setStatus(BatchStatus.UPCOMING);
        return toResponse(batchRepository.save(b));
    }

    @Override
    @Transactional
    public BatchListResponse update(Long id, BatchRequest r) {
        Batch b = batchRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Batch not found with id " + id));
        if (r.endDate().isBefore(r.startDate())) {
            throw new UnprocessableException("End date cannot be before start date");
        }
        int taken = b.getTotalSeats() - b.getAvailableSeats();
        if (r.totalSeats() < taken) {
            throw new UnprocessableException("Total seats cannot be less than seats already taken (" + taken + ")");
        }
        String code = r.batchCode().trim();
        if (!code.equals(b.getBatchCode()) && batchRepository.existsByBatchCode(code)) {
            throw new BusinessRuleException("Batch code already exists");
        }
        b.setBatchCode(code);
        b.setStartDate(r.startDate());
        b.setEndDate(r.endDate());
        b.setTiming(r.timing());
        b.setMode(r.mode());
        b.setTrainerName(r.trainerName());
        b.setTotalSeats(r.totalSeats());
        b.setAvailableSeats(r.totalSeats() - taken);   // keeps 0 <= available <= total
        if (r.status() != null) b.setStatus(r.status());
        return toResponse(b);                          // saved automatically at commit
    }

    private BatchListResponse toResponse(Batch b) {
        return new BatchListResponse(b.getId(), b.getCourse().getId(), b.getCourse().getTitle(),
                b.getBatchCode(), b.getStartDate(), b.getEndDate(), b.getTiming(), b.getMode().name(),
                b.getTrainerName(), b.getAvailableSeats(), b.getTotalSeats(), b.getStatus().name());
    }
}
