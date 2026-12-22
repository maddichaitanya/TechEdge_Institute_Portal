package com.techedge.portal.service.impl;

import com.techedge.portal.dto.request.CourseFilter;
import com.techedge.portal.dto.response.*;
import com.techedge.portal.entity.*;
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

    public CourseServiceImpl(CourseRepository courseRepository, TopicRepository topicRepository,
                             BatchRepository batchRepository, PricingService pricingService) {
        this.courseRepository = courseRepository;
        this.topicRepository = topicRepository;
        this.batchRepository = batchRepository;
        this.pricingService = pricingService;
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
}