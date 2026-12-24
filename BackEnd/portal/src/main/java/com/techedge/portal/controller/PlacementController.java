package com.techedge.portal.controller;

import com.techedge.portal.dto.request.CompanyRequest;
import com.techedge.portal.dto.request.PlacementRequest;
import com.techedge.portal.dto.response.*;
import com.techedge.portal.service.PlacementService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;


@RestController
@RequestMapping("/api/v1")
public class PlacementController {

    private final PlacementService placementService;

    public PlacementController(PlacementService placementService) {
        this.placementService = placementService;
    }

    @GetMapping("/placements")
    public ApiResponse<PageResponse<PlacementResponse>> list(
            @RequestParam(required = false) Long companyId,
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) BigDecimal minPackage,
            @PageableDefault(size = 10, sort = "placedOn", direction = Sort.Direction.DESC) Pageable pageable) {
        return ApiResponse.ok("Placements fetched successfully",
                placementService.list(companyId, courseId, year, minPackage, pageable));
    }

    @GetMapping("/placements/stats")
    public ApiResponse<PlacementStatsResponse> stats() {
        return ApiResponse.ok("Placement stats fetched successfully", placementService.stats());
    }

    @PostMapping("/placements")
    public ResponseEntity<ApiResponse<PlacementResponse>> create(@Valid @RequestBody PlacementRequest request) {
        PlacementResponse body = placementService.create(request);
        return ResponseEntity.created(URI.create("/api/v1/placements/" + body.id()))
                .body(ApiResponse.ok("Placement recorded", body));
    }

    @PutMapping("/placements/{id}")
    public ApiResponse<PlacementResponse> update(@PathVariable Long id,
                                                 @Valid @RequestBody PlacementRequest request) {
        return ApiResponse.ok("Placement updated", placementService.update(id, request));
    }

    @DeleteMapping("/placements/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        placementService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/companies")
    public ApiResponse<List<CompanyResponse>> companies() {
        return ApiResponse.ok("Companies fetched successfully", placementService.companies());
    }

    @PostMapping("/companies")
    public ResponseEntity<ApiResponse<CompanyResponse>> createCompany(@Valid @RequestBody CompanyRequest request) {
        CompanyResponse body = placementService.createCompany(request);
        return ResponseEntity.created(URI.create("/api/v1/companies/" + body.id()))
                .body(ApiResponse.ok("Company created", body));
    }
}
