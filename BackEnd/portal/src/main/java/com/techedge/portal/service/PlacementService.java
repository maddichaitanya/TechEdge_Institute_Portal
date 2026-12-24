package com.techedge.portal.service;

import com.techedge.portal.dto.request.CompanyRequest;
import com.techedge.portal.dto.request.PlacementRequest;
import com.techedge.portal.dto.response.CompanyResponse;
import com.techedge.portal.dto.response.PageResponse;
import com.techedge.portal.dto.response.PlacementResponse;
import com.techedge.portal.dto.response.PlacementStatsResponse;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;

public interface PlacementService {
    PageResponse<PlacementResponse> list(Long companyId, Long courseId, Integer year,
                                         BigDecimal minPackage, Pageable pageable);
    PlacementStatsResponse stats();
    PlacementResponse create(PlacementRequest request);
    PlacementResponse update(Long id, PlacementRequest request);
    void delete(Long id);
    List<CompanyResponse> companies();
    CompanyResponse createCompany(CompanyRequest request);
}
