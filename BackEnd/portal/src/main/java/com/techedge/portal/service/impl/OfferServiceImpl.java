package com.techedge.portal.service.impl;

import com.techedge.portal.dto.request.OfferDetailResponse;
import com.techedge.portal.dto.request.OfferRequest;
import com.techedge.portal.dto.response.LinkedCourseResponse;
import com.techedge.portal.entity.Course;
import com.techedge.portal.entity.Offer;
import com.techedge.portal.exception.BusinessRuleException;
import com.techedge.portal.exception.ResourceNotFoundException;
import com.techedge.portal.exception.UnprocessableException;
import com.techedge.portal.repository.CourseRepository;
import com.techedge.portal.repository.OfferRepository;
import com.techedge.portal.service.OfferService;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class OfferServiceImpl implements OfferService {

    private final OfferRepository offerRepository;
    private final CourseRepository courseRepository;

    public OfferServiceImpl(OfferRepository offerRepository, CourseRepository courseRepository) {
        this.offerRepository = offerRepository;
        this.courseRepository = courseRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<OfferDetailResponse> listLive() {
        return offerRepository.findLive(LocalDate.now()).stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<OfferDetailResponse> listAll() {
        return offerRepository.findAll(Sort.by(Sort.Direction.DESC, "validTo")).stream()
                .map(this::toResponse).toList();
    }

    @Override
    @Transactional
    public OfferDetailResponse create(OfferRequest r) {
        validateDates(r);
        String code = normalizeCode(r.couponCode());
        if (code != null && offerRepository.existsByCouponCode(code)) {
            throw new BusinessRuleException("Coupon code already exists");
        }
        Offer o = new Offer();
        o.setActive(true);
        fill(o, r, code);
        return toResponse(offerRepository.save(o));
    }

    @Override
    @Transactional
    public OfferDetailResponse update(Long id, OfferRequest r) {
        Offer o = findOffer(id);
        validateDates(r);
        String code = normalizeCode(r.couponCode());
        if (code != null && !code.equals(o.getCouponCode()) && offerRepository.existsByCouponCode(code)) {
            throw new BusinessRuleException("Coupon code already exists");
        }
        fill(o, r, code);
        return toResponse(o);
    }

    @Override
    @Transactional
    public void deactivate(Long id) {
        findOffer(id).setActive(false);
    }

    @Override
    @Transactional
    public void linkToCourse(Long courseId, Long offerId) {
        Course course = findCourse(courseId);
        Offer offer = findOffer(offerId);
        boolean linked = course.getOffers().stream().anyMatch(o -> o.getId().equals(offerId));
        if (linked) throw new BusinessRuleException("Offer is already linked to this course");
        course.getOffers().add(offer);
    }

    @Override
    @Transactional
    public void unlinkFromCourse(Long courseId, Long offerId) {
        Course course = findCourse(courseId);
        boolean removed = course.getOffers().removeIf(o -> o.getId().equals(offerId));
        if (!removed) throw new ResourceNotFoundException("Offer is not linked to this course");
    }

    private void validateDates(OfferRequest r) {
        if (r.validTo().isBefore(r.validFrom())) {
            throw new UnprocessableException("validTo cannot be before validFrom");
        }
    }

    private String normalizeCode(String code) {
        return (code == null || code.isBlank()) ? null : code.trim().toUpperCase();
    }

    private void fill(Offer o, OfferRequest r, String code) {
        o.setTitle(r.title().trim());
        o.setDescription(r.description());
        o.setDiscountPercentage(r.discountPercent());
        o.setCouponCode(code);
        o.setValidFrom(r.validFrom());
        o.setValidTo(r.validTo());
    }

    private Offer findOffer(Long id) {
        return offerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Offer not found with id " + id));
    }

    private Course findCourse(Long id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id " + id));
    }

    private OfferDetailResponse toResponse(Offer o) {
        LocalDate today = LocalDate.now();
        boolean live = o.isActive() && !today.isBefore(o.getValidFrom()) && !today.isAfter(o.getValidTo());
        return new OfferDetailResponse(o.getId(), o.getTitle(), o.getDescription(), o.getDiscountPercentage(),
                o.getCouponCode(), o.getValidFrom(), o.getValidTo(), o.isActive(), live);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LinkedCourseResponse> linkedCourses(Long offerId) {
        findOffer(offerId);                          // 404 if the offer does not exist
        return courseRepository.findByOfferId(offerId).stream()
                .map(c -> new LinkedCourseResponse(c.getId(), c.getCode(), c.getTitle(), c.isActive()))
                .toList();
    }

    @Override
    @Transactional
    public OfferDetailResponse activate(Long id) {
        Offer o = findOffer(id);
        o.setActive(true);
        return toResponse(o);
    }
}
