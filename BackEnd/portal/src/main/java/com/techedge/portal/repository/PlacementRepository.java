package com.techedge.portal.repository;

import com.techedge.portal.entity.Placement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface PlacementRepository
        extends JpaRepository<Placement, Long>, JpaSpecificationExecutor<Placement> {

    // loads student, user, company and course in ONE query (avoids N+1)
    @Override
    @EntityGraph(attributePaths = {"student", "student.user", "company", "course"})
    Page<Placement> findAll(Specification<Placement> spec, Pageable pageable);

    @Query("""
           select count(p) as totalPlaced,
                  max(p.packageLpa) as highestPackageLpa,
                  avg(p.packageLpa) as averagePackageLpa
           from Placement p
           """)
    PlacementStats loadStats();

    long countByPlacedOnBetween(LocalDate from, LocalDate to);

    // used to show "placed at" on testimonials, newest placement first
    @EntityGraph(attributePaths = "company")
    List<Placement> findByStudentIdInOrderByPlacedOnDesc(Collection<Long> studentIds);
}
