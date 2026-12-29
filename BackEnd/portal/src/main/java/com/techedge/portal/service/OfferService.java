package com.techedge.portal.service;

import com.techedge.portal.dto.request.OfferDetailResponse;
import com.techedge.portal.dto.request.OfferRequest;
import com.techedge.portal.dto.response.LinkedCourseResponse;

import java.util.List;

public interface OfferService {
    List<OfferDetailResponse> listLive();
    List<OfferDetailResponse> listAll();
    OfferDetailResponse create(OfferRequest request);
    OfferDetailResponse update(Long id, OfferRequest request);
    void deactivate(Long id);
    void linkToCourse(Long courseId, Long offerId);
    void unlinkFromCourse(Long courseId, Long offerId);
    List<LinkedCourseResponse> linkedCourses(Long offerId);
    OfferDetailResponse activate(Long id);
}