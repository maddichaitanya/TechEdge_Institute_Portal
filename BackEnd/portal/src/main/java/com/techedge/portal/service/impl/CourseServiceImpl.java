package com.techedge.portal.service.impl;

import com.techedge.portal.dto.request.CourseFilter;
import com.techedge.portal.dto.request.CourseRequest;
import com.techedge.portal.dto.response.*;
import com.techedge.portal.entity.*;
import com.techedge.portal.exception.BusinessRuleException;
import com.techedge.portal.exception.ResourceNotFoundException;
import com.techedge.portal.exception.UnprocessableException;
import com.techedge.portal.repository.*;
import com.techedge.portal.service.CourseService;
import com.techedge.portal.service.PricingService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CourseServiceImpl implements CourseService {

    private final CourseRepository courseRepository;
    private final TopicRepository topicRepository;
    private final BatchRepository batchRepository;
    private final PricingService pricingService;
    private  final EnrollmentRepository enrollmentRepository;

    public CourseServiceImpl(CourseRepository courseRepository, TopicRepository topicRepository,
                             BatchRepository batchRepository, PricingService pricingService,
                             EnrollmentRepository enrollmentRepository) {
        this.courseRepository = courseRepository;
        this.topicRepository = topicRepository;
        this.batchRepository = batchRepository;
        this.pricingService = pricingService;
        this.enrollmentRepository=enrollmentRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CourseSummaryResponse> getActiveCourses(CourseFilter filter, Pageable pageable) {
        if (filter.minFee() != null && filter.maxFee() != null
                && filter.minFee().compareTo(filter.maxFee()) > 0) {
            throw new UnprocessableException("minFee cannot be greater than maxFee");
        }
        return PageResponse.from(
                courseRepository.findAll(CourseSpecifications.activeMatching(filter), pageable)
                        .map(this::toSummary));
    }

    @Override
    @Transactional(readOnly = true)
    public CourseDetailResponse getCourseDetail(Long id) {
        Course c = courseRepository.findById(id)
                .filter(Course::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id " + id));

        List<Offer> live = pricingService.liveOffers(id);
        BigDecimal discounted = pricingService.bestOffer(live)
                .map(o -> pricingService.applyDiscount(c.getFee(), o)).orElse(null);

        List<TopicResponse> topics = topicRepository.findByCourseIdOrderBySortOrderAsc(id).stream()
                .map(t -> new TopicResponse(t.getId(), t.getTitle(), t.getSortOrder())).toList();

        List<BatchResponse> batches = batchRepository
                .findByCourseIdAndStatusNotOrderByStartDateAsc(id, BatchStatus.COMPLETED).stream()
                .map(b -> new BatchResponse(b.getId(), b.getBatchCode(), b.getStartDate(), b.getEndDate(),
                        b.getTiming(), b.getMode().name(), b.getTrainerName(),
                        b.getAvailableSeats(), b.getTotalSeats(), b.getStatus().name())).toList();

        List<OfferResponse> offers = live.stream()
                .map(o -> new OfferResponse(o.getId(), o.getTitle(), o.getDiscountPercentage(),
                        o.getCouponCode(), o.getValidTo())).toList();

        return new CourseDetailResponse(c.getId(), c.getCode(), c.getTitle(), c.getDescription(),
                c.getCategory().name(), c.getLevel().name(), c.getDurationWeeks(), c.getFee(),
                discounted, topics, batches, offers);
    }

    private CourseSummaryResponse toSummary(Course c) {
        Optional<Offer> best = pricingService.bestOffer(pricingService.liveOffers(c.getId()));
        return new CourseSummaryResponse(c.getId(), c.getCode(), c.getTitle(),
                c.getCategory().name(), c.getLevel().name(), c.getDurationWeeks(), c.getFee(),
                best.map(o -> pricingService.applyDiscount(c.getFee(), o)).orElse(null),
                best.map(Offer::getTitle).orElse(null),
                batchRepository.countByCourseIdAndStatus(c.getId(), BatchStatus.UPCOMING));
    }


    @Override
    @Transactional(readOnly = true)
    public PageResponse<CourseAdminResponse> getAllCourses(Pageable pageable) {
        return PageResponse.from(courseRepository.findAll(pageable).map(this::toAdmin));
    }

    @Override
    @Transactional
    public CourseAdminResponse create(CourseRequest r) {
        String code = r.code().trim().toUpperCase();
        if (courseRepository.existsByCode(code)) {
            throw new BusinessRuleException("Course code already exists");
        }
        Course c = new Course();
        c.setActive(true);
        fill(c, r, code);
        return toAdmin(courseRepository.save(c));
    }

    @Override
    @Transactional
    public CourseAdminResponse update(Long id, CourseRequest r) {
        Course c = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id " + id));
        String code = r.code().trim().toUpperCase();
        if (!code.equals(c.getCode()) && courseRepository.existsByCode(code)) {
            throw new BusinessRuleException("Course code already exists");
        }
        fill(c, r, code);
        return toAdmin(c);               // saved automatically when the transaction commits
    }

    @Override
    @Transactional
    public void deactivate(Long id) {
        Course c = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id " + id));

        // a course with open enrollments must not disappear
        if (enrollmentRepository.existsByBatchCourseIdAndStatusIn(id,
                List.of(EnrollmentStatus.APPLIED, EnrollmentStatus.APPROVED, EnrollmentStatus.ACTIVE))) {
            throw new BusinessRuleException("Course has open enrollments and cannot be deactivated");
        }
        c.setActive(false);              // soft delete: history stays safe
    }

    private void fill(Course c, CourseRequest r, String code) {
        c.setCode(code);
        c.setTitle(r.title().trim());
        c.setDescription(r.description());
        c.setCategory(r.category());
        c.setDurationWeeks(r.durationWeeks());
        c.setFee(r.fee());
        c.setLevel(r.level());
    }

    private CourseAdminResponse toAdmin(Course c) {
        return new CourseAdminResponse(c.getId(), c.getCode(), c.getTitle(), c.getDescription(),
                c.getCategory().name(), c.getLevel().name(), c.getDurationWeeks(), c.getFee(), c.isActive());
    }

    @Override
    @Transactional
    public CourseAdminResponse activate(Long id) {
        Course c = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id " + id));
        c.setActive(true);
        return toAdmin(c);
    }
}
