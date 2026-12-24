package com.techedge.portal.repository;

import com.techedge.portal.entity.Batch;
import com.techedge.portal.entity.BatchStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface BatchRepository extends JpaRepository<Batch,Long>, JpaSpecificationExecutor<Batch> {
        List<Batch> findByCourseIdAndStatusNotOrderByStartDateAsc(Long courseId, BatchStatus status);
        long countByCourseIdAndStatus(Long courseId, BatchStatus status);
        List<Batch> findByCourseIdOrderByStartDateAsc(Long courseId);
        boolean existsByBatchCode(String batchCode);

        @Modifying(flushAutomatically = true)
        @Query("update Batch b set b.availableSeats = b.availableSeats - 1 where b.id = :id and b.availableSeats > 0")
        int decrementSeat(@Param("id") Long id);

        @Modifying(flushAutomatically = true)
        @Query("update Batch b set b.availableSeats = b.availableSeats + 1 where b.id = :id and b.availableSeats < b.totalSeats")
        int incrementSeat(@Param("id") Long id);
}
