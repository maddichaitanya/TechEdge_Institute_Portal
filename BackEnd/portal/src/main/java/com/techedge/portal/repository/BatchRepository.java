package com.techedge.portal.repository;

import com.techedge.portal.entity.Batch;
import com.techedge.portal.entity.BatchStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface BatchRepository extends JpaRepository<Batch,Long>, JpaSpecificationExecutor<Batch> {
        List<Batch> findByCourseIdAndStatusNotOrderByStartDateAsc(Long courseId, BatchStatus status);
        long countByCourseIdAndStatus(Long courseId, BatchStatus status);
        List<Batch> findByCourseIdOrderByStartDateAsc(Long courseId);
        boolean existsByBatchCode(String batchCode);
}
