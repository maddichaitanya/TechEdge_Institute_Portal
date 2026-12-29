package com.techedge.portal.controller;

import com.techedge.portal.dto.request.OfferDetailResponse;
import com.techedge.portal.dto.request.OfferRequest;
import com.techedge.portal.dto.response.ApiResponse;
import com.techedge.portal.dto.response.LinkedCourseResponse;
import com.techedge.portal.service.OfferService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;


@RestController
@RequestMapping("/api/v1")
public class OfferController {

    private final OfferService offerService;

    public OfferController(OfferService offerService) { this.offerService = offerService; }

    @GetMapping("/offers")
    public ApiResponse<List<OfferDetailResponse>> live() {
        return ApiResponse.ok("Offers fetched successfully", offerService.listLive());
    }

    @GetMapping("/offers/all")
    public ApiResponse<List<OfferDetailResponse>> all() {
        return ApiResponse.ok("Offers fetched successfully", offerService.listAll());
    }

    @PostMapping("/offers")
    public ResponseEntity<ApiResponse<OfferDetailResponse>> create(@Valid @RequestBody OfferRequest request) {
        OfferDetailResponse body = offerService.create(request);
        return ResponseEntity.created(URI.create("/api/v1/offers/" + body.id()))
                .body(ApiResponse.ok("Offer created", body));
    }

    @PutMapping("/offers/{id}")
    public ApiResponse<OfferDetailResponse> update(@PathVariable Long id,
                                                   @Valid @RequestBody OfferRequest request) {
        return ApiResponse.ok("Offer updated", offerService.update(id, request));
    }

    @DeleteMapping("/offers/{id}")
    public ResponseEntity<Void> deactivate(@PathVariable Long id) {
        offerService.deactivate(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/courses/{courseId}/offers/{offerId}")
    public ApiResponse<Void> link(@PathVariable Long courseId, @PathVariable Long offerId) {
        offerService.linkToCourse(courseId, offerId);
        return ApiResponse.ok("Offer linked to course", null);
    }

    @DeleteMapping("/courses/{courseId}/offers/{offerId}")
    public ResponseEntity<Void> unlink(@PathVariable Long courseId, @PathVariable Long offerId) {
        offerService.unlinkFromCourse(courseId, offerId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/offers/{id}/courses")
    public ApiResponse<List<LinkedCourseResponse>> linkedCourses(@PathVariable Long id) {
        return ApiResponse.ok("Linked courses fetched successfully", offerService.linkedCourses(id));
    }

    @PatchMapping("/offers/{id}/activate")
    public ApiResponse<OfferDetailResponse> activate(@PathVariable Long id) {
        return ApiResponse.ok("Offer activated", offerService.activate(id));
    }
}
