package com.techedge.portal.service.impl;

import com.techedge.portal.dto.request.CompanyRequest;
import com.techedge.portal.dto.request.PlacementRequest;
import com.techedge.portal.dto.response.CompanyResponse;
import com.techedge.portal.dto.response.PageResponse;
import com.techedge.portal.dto.response.PlacementResponse;
import com.techedge.portal.dto.response.PlacementStatsResponse;
import com.techedge.portal.entity.Company;
import com.techedge.portal.entity.Course;
import com.techedge.portal.entity.Placement;
import com.techedge.portal.entity.Student;
import com.techedge.portal.exception.BusinessRuleException;
import com.techedge.portal.exception.ResourceNotFoundException;
import com.techedge.portal.exception.UnprocessableException;
import com.techedge.portal.repository.*;
import com.techedge.portal.service.PlacementService;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class PlacementServiceImpl implements PlacementService {

    private final PlacementRepository placementRepository;
    private final CompanyRepository companyRepository;
    private final StudentRepository studentRepository;
    private final CourseRepository courseRepository;

    public PlacementServiceImpl(PlacementRepository placementRepository, CompanyRepository companyRepository,
                                StudentRepository studentRepository, CourseRepository courseRepository) {
        this.placementRepository = placementRepository;
        this.companyRepository = companyRepository;
        this.studentRepository = studentRepository;
        this.courseRepository = courseRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<PlacementResponse> list(Long companyId, Long courseId, Integer year,
                                                BigDecimal minPackage, Pageable pageable) {
        Specification<Placement> spec = (root, q, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (companyId != null) p.add(cb.equal(root.get("company").get("id"), companyId));
            if (courseId != null)  p.add(cb.equal(root.get("course").get("id"), courseId));
            if (year != null) {
                p.add(cb.between(root.<LocalDate>get("placedOn"),
                        LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31)));
            }
            if (minPackage != null) {
                p.add(cb.greaterThanOrEqualTo(root.<BigDecimal>get("packageLpa"), minPackage));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        return PageResponse.from(placementRepository.findAll(spec, pageable).map(this::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public PlacementStatsResponse stats() {
        PlacementStats s = placementRepository.loadStats();
        long total = s.getTotalPlaced() == null ? 0 : s.getTotalPlaced();
        BigDecimal highest = s.getHighestPackageLpa() == null
                ? BigDecimal.ZERO.setScale(2) : s.getHighestPackageLpa();
        BigDecimal average = s.getAveragePackageLpa() == null
                ? BigDecimal.ZERO.setScale(2)
                : BigDecimal.valueOf(s.getAveragePackageLpa()).setScale(2, RoundingMode.HALF_UP);
        int year = LocalDate.now().getYear();
        long thisYear = placementRepository.countByPlacedOnBetween(
                LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));
        return new PlacementStatsResponse(total, companyRepository.count(), highest, average, thisYear);
    }

    @Override
    @Transactional
    public PlacementResponse create(PlacementRequest r) {
        Placement p = new Placement();
        fill(p, r);
        return toResponse(placementRepository.save(p));
    }

    @Override
    @Transactional
    public PlacementResponse update(Long id, PlacementRequest r) {
        Placement p = placementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Placement not found with id " + id));
        fill(p, r);
        return toResponse(p);                        // saved automatically at commit
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (!placementRepository.existsById(id)) {
            throw new ResourceNotFoundException("Placement not found with id " + id);
        }
        placementRepository.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CompanyResponse> companies() {
        return companyRepository.findAll(Sort.by("name")).stream().map(this::toCompany).toList();
    }

    @Override
    @Transactional
    public CompanyResponse createCompany(CompanyRequest r) {
        String name = r.name().trim();
        if (companyRepository.existsByNameIgnoreCase(name)) {
            throw new BusinessRuleException("Company already exists");
        }
        Company c = new Company();
        c.setName(name);
        c.setIndustry(r.industry());
        c.setWebsite(r.website());
        c.setLogoUrl(r.logoUrl());
        return toCompany(companyRepository.save(c));
    }

    private void fill(Placement p, PlacementRequest r) {
        if (r.placedOn().isAfter(LocalDate.now())) {
            throw new UnprocessableException("placedOn cannot be in the future");
        }
        Student student = studentRepository.findById(r.studentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id " + r.studentId()));
        Company company = companyRepository.findById(r.companyId())
                .orElseThrow(() -> new ResourceNotFoundException("Company not found with id " + r.companyId()));
        Course course = null;
        if (r.courseId() != null) {
            course = courseRepository.findById(r.courseId())
                    .orElseThrow(() -> new ResourceNotFoundException("Course not found with id " + r.courseId()));
        }
        p.setStudent(student);
        p.setCompany(company);
        p.setCourse(course);
        p.setJobTitle(r.jobTitle().trim());
        p.setPackageLpa(r.packageLpa());
        p.setPlacedOn(r.placedOn());
    }

    private PlacementResponse toResponse(Placement p) {
        return new PlacementResponse(p.getId(), p.getStudent().getUser().getFullName(),
                p.getCourse() == null ? null : p.getCourse().getTitle(),
                p.getCompany().getName(), p.getCompany().getLogoUrl(),
                p.getJobTitle(), p.getPackageLpa(), p.getPlacedOn());
    }

    private CompanyResponse toCompany(Company c) {
        return new CompanyResponse(c.getId(), c.getName(), c.getIndustry(), c.getWebsite(), c.getLogoUrl());
    }
}
